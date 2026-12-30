import fs from 'node:fs'
import {join} from 'node:path'
import assert from 'node:assert/strict'
import {chromium} from 'playwright-core'
import {start} from './server.mjs'
import {root,hash} from './config.mjs'
const base=fs.mkdtempSync(join(root,'private/webtest-'))
console.log(base)
const server=await start({base,port:0,audit:true}),url=server.origin
let browser,results=[],errors=[],axe=[],security=[],offlineErrors=[],forcingOffline=false
const note=(k,v)=>fs.writeFileSync(join(base,k+'.json'),JSON.stringify(v,null,2))
try{
browser=await chromium.launch({channel:'msedge',args:['--disable-background-networking']})
const p=await browser.newPage({viewport:{width:1440,height:940}})
p.on('pageerror',e=>errors.push(e.message))
p.on('console',m=>{
 if(m.type()!=='error')return
 if(forcingOffline&&m.text()==='Failed to load resource: net::ERR_INTERNET_DISCONNECTED')offlineErrors.push(m.text())
 else errors.push(m.text())
})
await p.route('**/*',r=>new URL(r.request().url()).origin===url?r.continue():r.abort())
const id=op=>'[data-op="'+op+'"]'
const text=s=>p.locator(s).innerText()
const wait=()=>p.waitForFunction(()=>document.querySelector('#controls').getAttribute('aria-busy')==='false'||document.querySelector('#connection').textContent==='Disconnected',null,{timeout:270000})
await p.goto(url)
await p.locator('#code').waitFor({state:'visible'})
const challenge=(await text('#code')).split(' ').at(-1)
assert.match(challenge,/^[a-f0-9]{12}$/)
const token=await p.evaluate(()=>sessionStorage.efLocal)
async function probe(label,status,path,headers={},method='POST',body){
 const r=await fetch(url+path,{method,headers:{origin:url,'content-type':'application/json','x-ef-session':token,'x-ef-request':'a'.repeat(32),...headers},body})
 const t=await r.text()
 assert.equal(r.status,status,label);assert.doesNotMatch(t,/Users\\|\.jar|password|USERNAME/i)
 security.push([label,r.status]);note('security',security)
}
await probe('pending',401,'/api/status')
fs.writeFileSync(join(base,'approve-'+challenge),'')
await p.locator(id('init')+':enabled').waitFor()
await probe('wrong session',401,'/api/run',{'x-ef-session':'b'.repeat(64)})
await probe('wrong origin',403,'/api/run',{origin:'http://127.0.0.1:1'})
await probe('unknown operation',404,'/api/shell')
await probe('path',404,'/api/run?repo=local')
await probe('input',400,'/api/run',{},'POST','{"path":"anything"}')
await probe('content type',400,'/api/run',{'content-type':'text/plain'})
await probe('invalid request id',400,'/api/run',{'x-ef-request':'invalid'})
await probe('uninitialized',412,'/api/run')
await probe('wrong method',405,'/api/run',{},'PUT')
for(const f of ['/private/e283qa/ef.jar','/private/runtime-45ee5c3/ef.jar','/private/runtime-45ee5c3/build-provenance.json','/private/runtime-45ee5c3/config-original.mjs','/private/portable-build-example/build.log','/.git/config','/live/server.mjs','/backend/pom.xml','/api/status'])await probe(f,404,f,{},'GET')
const cli=()=>fs.readFileSync(join(base,'cli.jsonl'),'utf8').trim().split('\n').map(JSON.parse)
const capture=async name=>{
 await p.screenshot({path:join(base,name+'.png'),fullPage:true})
 if(!await p.evaluate(()=>!!window.axe))await p.evaluate(fs.readFileSync('node_modules/axe-core/axe.min.js','utf8'))
 const a=await p.evaluate(async()=>{const r=await window.axe.run(document,{runOnly:['wcag2a','wcag2aa','wcag21a','wcag21aa']});return {violations:r.violations.map(v=>[v.id,v.nodes.map(n=>n.target)]),incomplete:r.incomplete.map(v=>v.id)}})
 axe.push([name,a]);note('axe',axe)
}
async function execute(op,expected){
 const b=p.locator(id(op))
 if(!await b.isVisible())await p.locator('#advanced summary').click()
 const before=fs.existsSync(join(base,'cli.jsonl'))?cli().length:0
 await b.click()
 if(op==='run'&&results.length===1){
  assert.ok(await b.isDisabled())
  await probe('concurrent',409,'/api/run')
  await p.screenshot({path:join(base,'progress.png'),fullPage:true})
 }
 await wait()
 const verdict=await text('#verdict'),msg=await text('#message')
 const item={op,expected,verdict,msg,ok:false}
 results.push(item)
 try{
  assert.equal(verdict,expected)
  const calls=cli().slice(before),x=calls.at(-1).x,h=calls.at(-2).x
  assert.equal(x.operation,'gate');assert.equal(h.operation,'history')
  assert.equal(x.verdict,verdict);assert.equal(x.gate,expected==='PASS'?'ALLOW':'BLOCK')
  assert.equal(await text('#gate'),'Test gate · '+x.gate)
  assert.equal(await text('#target'),x.target);assert.equal(await text('#tested'),x.tested??'—')
  const facts=await p.locator('#facts dd').allTextContents()
  assert.equal(facts[1],x.runId??'No attempt')
  if(x.results)assert.equal(facts[2],[x.results.passed.length+' passed',x.results.failed.length+' failed',x.results.errors.length+' errors',x.results.skipped.length+' skipped'].join(' · '))
  assert.equal(await p.locator('#historyList details').count(),h.history.length)
  const api=await (await fetch(url+'/api/job',{method:'POST',headers:{origin:url,'content-type':'application/json','x-ef-session':token,'x-ef-request':(await (await fetch(url+'/api/status',{method:'POST',headers:{origin:url,'content-type':'application/json','x-ef-session':token}})).json()).job}})).json()
  assert.doesNotMatch(JSON.stringify(api),/Users\\|\.jar|SystemRoot|APPDATA|\.xml|\.git\/|password/i)
  const data=api.data
  if(data.digest){
   const f=join(base,data.fixture,'.evidenceflow/attempts',String(x.sequence).padStart(8,'0'),'manifest.json')
   assert.equal(hash(f),data.digest)
   const m=JSON.parse(fs.readFileSync(f));assert.equal(m.execution.elapsedMs,data.duration);assert.equal(m.evidenceId,x.runId)
   assert.equal(facts[3],data.duration+' ms')
  }
  if(op==='import')assert.match(msg,/UNCHANGED/)
  if(op==='export')assert.match(msg,/EXPORTED/)
  if(op==='invalid'){assert.ok(calls.some(a=>a.x.verdict==='INVALID_EVIDENCE'));assert.match(msg,/malformed XML rejected · Current local gate · PASS · ALLOW/)}
  item.calls=calls.map(a=>a.x.operation);item.id=x.runId;item.target=x.target;item.ok=true
 }catch(e){item.failure=e.message;console.log('FAIL',e.message)}
 note('results',results);console.log(op,verdict,msg)
}
for(const [op,verdict] of Object.entries({init:'MISSING',run:'PASS',verify:'PASS',gate:'PASS',history:'PASS',export:'PASS',import:'PASS',invalid:'PASS',dirty:'DIRTY_WORKTREE',stale:'STALE',changed:'STALE',fail:'FAILED',multiple:'FAILED',recover:'PASS',skip:'INCOMPLETE',pass:'PASS',interrupt:'INCOMPLETE',policy:'STALE',corrupt:'INTEGRITY_FAILURE',delete:'INTEGRITY_FAILURE',conflict:'CONFLICTING_EVIDENCE',missing:'MISSING'})){
 await execute(op,verdict)
 if(op==='run'){
  await p.locator('#proof').locator('..').locator('summary').click()
  await p.locator('#historyList summary').first().click()
  await capture('desktop')
  const rid=results.at(-1).id
  await p.reload()
  await p.locator('#verdict').getByText('PASS',{exact:true}).waitFor({timeout:90000})
  assert.equal(await p.locator('#facts dd').nth(1).textContent(),rid)
  await execute('import','PASS')
 }
 if(op==='fail'){
  await p.setViewportSize({width:390,height:844});await capture('mobile')
  for(const [width,height] of [[320,568],[375,812],[390,844],[768,1024],[1024,768],[1366,768],[1440,900],[1920,1080]]){
   await p.setViewportSize({width,height})
   const overflow=await p.evaluate(()=>[document.documentElement,...document.querySelectorAll('.panel,.commit,.tools,dd,button,summary')].filter(n=>n.scrollWidth>n.clientWidth+1).map(n=>n.className||n.tagName))
   if(overflow.length)errors.push([width,overflow])
  }
  await execute('export','FAILED')
 }
 if(op==='corrupt')await capture('integrity')
}
await p.locator('a[href="/examples"]').click()
await p.waitForSelector('#choices button')
assert.match(await text('#source'),/Verified backend c09c049/)
await p.locator('#choices button').nth(3).click()
assert.match(await text('#result'),/Simulated scenario/)
await p.locator('#choices button').first().click()
assert.match(await text('#result'),/Historical replay/)
await p.goBack()
await p.waitForFunction(()=>document.querySelector('#verdict')?.textContent==='MISSING',null,{timeout:90000})
note('errors',errors)
assert.deepEqual(errors,[])
forcingOffline=true
await p.context().setOffline(true)
await p.locator('#retryLive').waitFor({timeout:18000})
assert.equal(await text('#gate'),'Gate closed')
assert.equal(await text('#connection'),'Disconnected')
note('offline',{state:await text('#connection'),gate:await text('#gate'),offlineErrors})
console.log('complete',results.filter(x=>x.ok).length,errors,axe)
assert.ok(results.every(x=>x.ok));assert.deepEqual(errors,[]);assert.ok(axe.every(x=>!x[1].violations.length))
}finally{await browser?.close();server.close()}
