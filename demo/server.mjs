import http from 'node:http'
import {execFile} from 'node:child_process'
import {resolve,join} from 'node:path'
import {accessSync,constants,readFileSync} from 'node:fs'
import {performance} from 'node:perf_hooks'
import {scenarios} from './scenarios.mjs'
import {pathToFileURL} from 'node:url'
import assert from 'node:assert/strict'

const ids=['above','below','boundary','negative'].map(s=>'parcel.FeeTest#'+s)
const sha=/^[a-f0-9]{40}$/
const log=fields=>console.log(JSON.stringify({at:new Date().toISOString(),...fields}))
function project(key,meta,x,exit){
  assert.equal(x.operation,'verify')
  assert.equal(x.version,1)
  assert.equal(x.scope.requirementId,'FEE-1')
  assert.equal(x.scope.suiteId,'parcel-fee')
  assert.deepEqual(x.scope.required,ids)
  assert.equal(x.target,meta.head)
  assert.match(x.target,sha)
  if(x.tested!==null)assert.match(x.tested,sha)
  assert.equal(x.verdict,scenarios[key])
  const pass=x.verdict==='PASS'
  assert.equal(exit,pass?0:1)
  assert.equal(x.gate,pass?'ALLOW':'BLOCK')
  if(pass){
    assert.equal(x.runnerExit,0)
    assert.equal(x.target,x.tested)
    assert.deepEqual(x.results.executed,ids)
    assert.deepEqual(x.results.passed,ids)
    for(const field of ['errors','failed','skipped'])assert.deepEqual(x.results[field],[])
  }
  if(key==='stale')assert.ok(x.tested&&x.target!==x.tested)
  assert.equal(meta.replay,key==='duplicate'?'UNCHANGED':key==='conflict'?'QUARANTINED':null)
  const cases=x.results?ids.map(id=>{
    const outcomes=['passed','failed','errors','skipped'].filter(k=>x.results[k].includes(id))
    assert.equal(outcomes.length,1)
    return {id,outcome:outcomes[0]}
  }):[]
  const reasons=Object.values(x.findings).flat().map(r=>{
    assert.match(r,/^[A-Z_]+(?: parcel\.FeeTest#[a-z]+)?$/)
    return r
  })
  assert.match(x.action,/^[A-Za-z .,]+$/)
  return {key,target:x.target,tested:x.tested,verdict:x.verdict,gate:x.gate,action:x.action,
    cases,reasons,replay:meta.replay,runnerExit:x.runnerExit,verifiedAt:new Date().toISOString()}
}

export function createDemo({root=resolve('fixtures'),jar=resolve('ef.jar'),origin,timeout=60000,limit=30}){
  const files=new Map([['/','demo/index.html'],['/app.js','demo/app.js'],['/demo.css','demo/demo.css'],
    ['/project','demo/project.html'],['/project.js','demo/project.js'],['/project.css','demo/project.css'],
    ['/generate.mjs','demo/generate.mjs'],['/style.css','frontend/style.css'],['/mark.svg','frontend/mark.svg']].map(([uri,path])=>[uri,readFileSync(path)]))
  const fixtures=new Map(Object.keys(scenarios).map(k=>['/verify/'+k,
    {key:k,meta:JSON.parse(readFileSync(join(root,k+'.json'),'utf8'))}]))
  accessSync(jar,constants.R_OK)
  for(const {key} of fixtures.values()){
    accessSync(join(root,key,'.evidenceflow/registration.json'),constants.R_OK)
    accessSync(join(root,key,'.evidenceflow/lock'),constants.W_OK)
  }
  let busy=false,closing=false,tokens=limit,last=performance.now(),active
  const server=http.createServer({maxHeaderSize:8192,requestTimeout:7000,headersTimeout:5000},async(req,res)=>{
    const url=req.url
    const upload=url==='/api/review' && req.method==='POST'
    const reply=(status,body,type='application/json')=>{
      if(res.destroyed)return
      const data=Buffer.isBuffer(body)?body:Buffer.from(JSON.stringify(body))
      res.writeHead(status,{'Content-Type':type,'Content-Length':data.length,'Cache-Control':'no-store',
        'X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY',
        'Cross-Origin-Resource-Policy':'same-origin','Permissions-Policy':'camera=(), microphone=(), geolocation=()',
        'Content-Security-Policy':"default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'"+
          (url==='/project'?' https://api.github.com':'')+"; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"})
      res.end(data)
    }
    const deny=(n,error)=>{if(n!==429&&n!==404)log({event:'refused',status:n});reply(n,{error})}
    if(closing)return reply(503,{error:'Stopping'})
    const length=Number(req.headers['content-length'])
    if(req.headers['transfer-encoding']||(!upload&&!['0',undefined].includes(req.headers['content-length']))){
      res.shouldKeepAlive=false
      return deny(413,'No body accepted')
    }
    if(upload){
      res.shouldKeepAlive=false
      if(!Number.isSafeInteger(length)||length<2||length>1048576)return deny(413,'Send 2 bytes to 1 MiB of JSON.')
      if(req.headers['content-type']!=='application/json'||req.headers['content-encoding'])return deny(415,'Expected uncompressed JSON.')
    }
    if(req.method==='GET'||req.method==='HEAD'){
      if(url==='/health'||url==='/ready')return reply(200,{status:'ready'})
      if(files.has(url))return reply(200,files.get(url),url==='/'||url==='/project'?'text/html; charset=utf-8':
        url==='/generate.mjs'?'text/plain; charset=utf-8':
        url.endsWith('.js')?'text/javascript':url.endsWith('.svg')?'image/svg+xml':'text/css')
    }
    if(!upload&&(req.method!=='POST'||!fixtures.has(url)))return deny(404,'Unknown operation')
    const allowed=origin||'http://127.0.0.1:'+server.address().port
    if(req.headers.host!==new URL(allowed).host||req.headers.origin!==allowed||
       req.headers['x-evidenceflow']!=='verify'||(req.headers['sec-fetch-site']&&req.headers['sec-fetch-site']!=='same-origin'))
      return deny(403,'Same-origin requests only')
    const now=performance.now()
    tokens=Math.min(limit,tokens+(now-last)*limit/60000)
    last=now
    if(tokens<1){res.setHeader('Retry-After',String(Math.ceil(60/limit)));return deny(429,'Slow down and retry')}
    if(busy)return deny(409,'Verifier busy. Try again shortly.')
    tokens--
    busy=true
    let input
    if(upload){
      const abort=()=>req.destroy()
      active=abort
      const deadline=setTimeout(abort,7000)
      try{
        input=Buffer.alloc(length)
        let offset=0
        for await(const chunk of req)offset+=chunk.copy(input,offset)
        if(offset!==length||closing||res.destroyed)throw Error()
      }catch{
        busy=false
        return deny(400,'Upload interrupted.')
      }finally{clearTimeout(deadline);active=null}
    }
    const {key,meta}=fixtures.get(url)??{}
    const started=performance.now()
    let expired=false
    const child=execFile('java',['-Xmx128m','-XX:ActiveProcessorCount=1','-XX:+UseSerialGC','-XX:TieredStopAtLevel=1',
      '-XX:-UsePerfData',...(upload?['-cp',jar,'ef.Upload']:['-jar',jar,'verify','--json'])],
      {cwd:upload?undefined:join(root,key),encoding:'utf8',maxBuffer:131072,windowsHide:true,detached:process.platform!=='win32'},
      (err,out)=>{
        clearTimeout(timer)
        active=null
        busy=false
        try{
          if(expired||closing)throw Error()
          if(upload){
            if(err?.code===2)return deny(422,'Invalid project fields, manifest or Surefire XML. Check names, counts and supported format.')
            if(err)throw Error()
            const result=JSON.parse(out)
            assert.equal(result.gate,'BLOCK')
            assert.equal(result.provenance,'UNAUTHENTICATED_UPLOAD')
            return reply(200,{...result,reviewedAt:new Date().toISOString()})
          }
          if(err&&err.code!==1)throw Error()
          const decision=project(key,meta,JSON.parse(out),err?.code??0)
          log({event:'verified',key,ms:Math.round(performance.now()-started),verdict:decision.verdict})
          reply(200,decision)
        }catch{deny(expired?504:503,'Verification unavailable. No gate decision.')}
      })
    active=()=>{
      expired=true
      if(!child.pid)return
      try{
        if(process.platform==='win32')child.kill('SIGKILL')
        else process.kill(-child.pid,'SIGKILL')
      }catch(e){if(e.code!=='ESRCH'){closing=true;log({event:'cleanup_uncertain'})}}
    }
    const timer=setTimeout(active,timeout)
    if(upload){
      child.stdin.on('error',()=>{}) // Exit status and complete JSON are checked above.
      child.stdin.end(input)
    }
  })
  server.maxConnections=48
  server.maxRequestsPerSocket=60
  server.setTimeout(75000,s=>s.destroy())
  const close=()=>{closing=true;active?.();server.close();server.closeIdleConnections()}
  return {server,close}
}
if(process.argv[1]&&pathToFileURL(process.argv[1]).href===import.meta.url){
    log({
    event:'runtime_identity',
    uid:process.getuid?.(),
    gid:process.getgid?.(),
    groups:process.getgroups?.()
  })
  const host=process.env.RENDER_EXTERNAL_HOSTNAME
  if(process.env.RENDER&&!host)throw Error('Missing Render hostname')
  if(host)assert.match(host,/^[a-z0-9-]+\.onrender\.com$/)
  const port=Number(process.env.PORT||10000)
  assert.ok(Number.isInteger(port)&&port>0&&port<=65535)
  const {server,close}=createDemo({origin:host?'https://'+host:undefined})
  server.listen(port,process.env.CONTAINER==='1'?'0.0.0.0':'127.0.0.1',()=>log({event:'ready',port}))
  process.once('SIGTERM',close)
  process.once('SIGINT',close)
}
