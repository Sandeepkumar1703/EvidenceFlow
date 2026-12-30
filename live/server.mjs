import {createServer} from 'node:http'
import fs from 'node:fs'
import {join,resolve} from 'node:path'
import {fork,execFile} from 'node:child_process'
import {randomBytes} from 'node:crypto'
import {pathToFileURL} from 'node:url'
import ts from 'typescript'
import {root,prepare,environment,operations,revision} from './config.mjs'

const read=f=>fs.readFileSync(join(root,f),'utf8').replace(/^\uFEFF/,'')
function assets(){
 const files=new Map()
 function add(route,file,type){
  let body=read(file)
  if(file.endsWith('.ts'))body=ts.transpileModule(body,{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.ES2022}}).outputText
  files.set(route,{body,type})
 }
 add('/','live/index.html','text/html')
 add('/live.js','live/ui.ts','text/javascript')
 add('/live.css','live/live.css','text/css')
 add('/examples','frontend/index.html','text/html')
 add('/style.css','frontend/style.css','text/css')
 add('/app.js','frontend/app.ts','text/javascript')
 add('/mark.svg','frontend/mark.svg','image/svg+xml')
 return files
}
export async function start({base=join(root,'private/live'),port=4175,audit=false,timeout=240000,ttl=3600000}={}){
 const files=assets()
 prepare(base)
 const lock=join(base,'server.lock'),stop=join(base,'stop')
 if(fs.existsSync(lock)){
  const pid=Number(fs.readFileSync(lock,'utf8'))
  try{process.kill(pid,0);throw Error('Live server already running')}catch(e){if(e.code!=='ESRCH')throw e}
  fs.unlinkSync(lock)
 }
 fs.writeFileSync(lock,String(process.pid),{flag:'wx'})
 if(fs.existsSync(stop))fs.unlinkSync(stop)
 let origin,host,session,expires=0,busy=false,job=null,closing=false,cleanupFailed=false,started=0
 const pending=new Map(),seen=new Set()
 const hasRepo=()=>fs.existsSync(join(base,'active.json'))
 const tick=()=>Date.now()
 function launch(op,key){
  busy=true;started++
  const j=job={key,op,phase:'Checking fixture',since:tick()}
  const child=fork(join(root,'live/worker.mjs'),[op,...(audit?['audit']:[])],{
   cwd:base,env:environment(base),execArgv:['--max-old-space-size=96'],windowsHide:true,
   stdio:['ignore','ignore',audit?'inherit':'ignore','ipc']
  })
  let result,closed=false,stopping=false
  const release=()=>{if(closed&&!stopping)busy=false}
  const timer=setTimeout(()=>{
   // Publish before stopping the tree. Late IPC must never turn a timeout into PASS.
   j.done=true
   j.error='Execution timed out'
   stopping=true
   const stopped=error=>{
    if(error){
     // Keep authenticated status/job reads available. Refuse further work until restart.
     cleanupFailed=true
     if(!closed)child.kill()
    }
    stopping=false
    release()
   }
   if(!child.pid||child.exitCode!==null||child.signalCode!==null){stopped(Error('Worker exited'));return}
   try{
    execFile('C:/Windows/System32/taskkill.exe',['/PID',String(child.pid),'/T','/F'],
     {windowsHide:true,timeout:10000},stopped)
   }catch(e){stopped(e)}
  },timeout)
  child.on('message',m=>{if(j.done)return;if(m.phase)j.phase=m.phase;else result=m})
  child.on('error',()=>{result={error:'Worker unavailable'}})
  child.once('close',code=>{
   clearTimeout(timer)
   closed=true
   if(!j.done){
    j.done=true
    if(code!==0||!result?.data)j.error=result?.error||'Worker unavailable'
    else j.data=result.data
   }
   release()
  })
 }
 const server=createServer({maxHeaderSize:8192,requestTimeout:8000,headersTimeout:5000},(req,res)=>{
  res.setHeader('Content-Security-Policy',"default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'")
  res.setHeader('X-Content-Type-Options','nosniff')
  res.setHeader('Referrer-Policy','no-referrer')
  res.setHeader('Cache-Control','no-store')
  res.setHeader('Cross-Origin-Resource-Policy','same-origin')
  const send=(code,obj={})=>{res.writeHead(code,{'Content-Type':'application/json'});res.end(JSON.stringify(obj))}
  try{
   if(req.headers.host!==host||req.headersDistinct.host?.length!==1)return send(403)
   if(req.method==='GET'){
    const file=files.get(req.url)
    if(!file)return send(404)
    res.writeHead(200,{'Content-Type':file.type+'; charset=utf-8'});return res.end(file.body)
   }
   if(req.method!=='POST')return send(405)
   if(req.headers.origin!==origin||req.headers['sec-fetch-site']&&req.headers['sec-fetch-site']!=='same-origin')return send(403)
   if(req.headers['content-length']!=='0'||req.headers['transfer-encoding']||req.headers['content-type']!=='application/json')return send(400)
   const token=req.headers['x-ef-session']
   if(typeof token!=='string'||!/^[a-f0-9]{64}$/.test(token))return send(401)
   if(closing)return send(503)
   if(req.url==='/api/pair'){
    if(token===session&&expires>tick())return send(200,{ready:true})
    for(const [k,c] of pending)if(c.until<tick())pending.delete(k)
    if(!pending.has(token)){
     if(pending.size>=10)return send(429)
     pending.set(token,{id:randomBytes(6).toString('hex'),until:tick()+180000})
    }
    const {id}=pending.get(token),file=join(base,'approve-'+id)
    if(!fs.existsSync(file))return send(202,{id})
    if(busy)return send(409)
    fs.unlinkSync(file);pending.delete(token);session=token;expires=tick()+ttl;seen.clear()
    return send(200,{ready:true})
   }
   if(token!==session||tick()>=expires)return send(401)
   if(req.url==='/api/status')return send(200,{revision,initialized:hasRepo(),busy,job:job?.key,expires})
   const key=req.headers['x-ef-request']
   if(typeof key!=='string'||!/^[0-9a-f]{32}$/.test(key))return send(400)
   if(req.url==='/api/job')return job?.key===key?send(200,job):send(404)
   const op=operations.find(x=>req.url==='/api/'+x)
   if(!op)return send(404)
   if(busy||seen.has(key))return send(409)
   if(cleanupFailed)return send(503)
   if(!hasRepo()&&!['init','missing'].includes(op))return send(412)
   if(started>=150||fs.readdirSync(base).length>=150)return send(429)
   seen.add(key)
   try{launch(op,key)}catch{busy=false;job={key,done:true,error:'Worker unavailable'}}
   return send(202,{key})
  }catch{send(500)}
 })
 server.maxConnections=20
 server.setTimeout(10000)
 await new Promise((accept,reject)=>{
  server.once('error',e=>{if(e.code==='EADDRINUSE')server.listen(0,'127.0.0.1');else reject(e)})
  server.once('listening',accept);server.listen(port,'127.0.0.1')
 })
 host='127.0.0.1:'+server.address().port;origin='http://'+host
 function close(){closing=true}
 const monitor=setInterval(()=>{
  if(fs.existsSync(stop))close()
  if(!closing||busy)return
  clearInterval(monitor);server.close();server.closeAllConnections()
  fs.unlinkSync(lock)
 },500)
 return {origin,close,server}
}
if(import.meta.url===pathToFileURL(process.argv[1]).href){
 const service=await start()
 console.log('EvidenceFlow live '+service.origin+'/')
 console.log('Approve the browser code with live-approve.cmd CODE in this project. Use live-stop.cmd to stop.')
 process.on('SIGINT',service.close);process.on('SIGTERM',service.close)
}
