// Run in its own Node process. Exercise the real browser, server and worker.
// Report a failed cleanup only after actual process-tree termination has finished.
import cp from 'node:child_process'
import {syncBuiltinESMExports} from 'node:module'
import {once} from 'node:events'
import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'
import fs from 'node:fs'
import {join} from 'node:path'
import {root} from './config.mjs'
import {start} from './server.mjs'

const base=fs.mkdtempSync(join(root,'private/timeout-'))
const {execFile,fork}=cp
let worker,finish,closed,teardown=false
cp.fork=(file,...args)=>{
 const child=fork(file,...args)
 if(file===join(root,'live/worker.mjs')){
  worker=child
  closed=once(child,'close')
 }
 return child
}
cp.execFile=(file,...args)=>{
 if(file!=='C:/Windows/System32/taskkill.exe')return execFile(file,...args)
 const callback=args.pop()
 return execFile(file,...args,err=>{
  if(err&&worker.exitCode===null&&worker.signalCode===null)worker.kill()
  finish=()=>callback(Error('Simulated cleanup failure'))
  if(teardown)finish()
 })
}
syncBuiltinESMExports()
let browser,s
try{
 s=await start({base,port:0,timeout:80})
 browser=await chromium.launch({channel:'msedge',args:['--disable-background-networking']})
 const p=await browser.newPage()
 await p.route('**/*',r=>new URL(r.request().url()).origin===s.origin?r.continue():r.abort())
 await p.goto(s.origin)
 const code=p.locator('#code')
 await code.waitFor()
 const id=(await code.innerText()).split(' ').at(-1)
 assert.match(id,/^[a-f0-9]{12}$/)
 fs.writeFileSync(join(base,'approve-'+id),'')
 await p.locator('[data-op=init]').click()
 await p.getByText(/Execution timed out/).waitFor({timeout:15000})
 const state=()=>p.evaluate(async()=>{
  const headers={'content-type':'application/json','x-ef-session':sessionStorage.efLocal}
  const send=(op,key)=>fetch('/api/'+op,{method:'POST',headers:key?{...headers,'x-ef-request':key}:headers})
  const status=await (await send('status')).json()
  const job=await (await send('job',status.job)).json()
  return [status.busy,job.done,job.error,!!job.data,(await send('init',status.job)).status,
   (await send('init',crypto.randomUUID().replaceAll('-',''))).status]
 })
 assert.deepEqual(await state(),[true,true,'Execution timed out',false,409,409])
 for(let i=0;!finish&&i<120;i++)await new Promise(r=>setTimeout(r,100))
 assert.ok(finish)
 await closed
 finish();finish=null
 assert.deepEqual(await state(),[false,true,'Execution timed out',false,409,503])
 assert.equal(await p.locator('#gate').innerText(),'Gate closed')
 assert.throws(()=>process.kill(worker.pid,0),{code:'ESRCH'})
 console.log('PASS terminal timeout, cleanup barrier, failure latch, duplicate, conflict, gate and worker exit')
}finally{
 cp.execFile=execFile;cp.fork=fork;syncBuiltinESMExports()
 await browser?.close()
 if(s){
  const stopped=once(s.server,'close')
  s.close()
  teardown=true
  finish?.()
  await stopped
 }
}
