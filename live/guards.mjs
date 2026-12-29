import {start} from './server.mjs'
import {root} from './config.mjs'
import {join} from 'node:path'
import fs from 'node:fs'
import http from 'node:http'
import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'
const dir=fs.mkdtempSync(join(root,'private/guards-'))
console.log(dir)
const browser=await chromium.launch({channel:'msedge',args:['--disable-background-networking']})
async function scenario(name,settings,run){
 const s=await start({base:dir,port:0,...settings})
 const stopped=new Promise(r=>s.server.once('close',r))
 const p=await browser.newPage({viewport:{width:375,height:812}})
 try{
  await p.route('**/*',r=>new URL(r.request().url()).origin===s.origin?r.continue():r.abort())
  await p.goto(s.origin)
  await p.locator('#code').waitFor()
  const id=(await p.locator('#code').innerText()).split(' ').at(-1)
  assert.match(id,/^[a-f0-9]{12}$/)
  fs.writeFileSync(join(dir,'approve-'+id),'')
  await p.locator('#controls').waitFor()
  await run(p,s)
  console.log(name,'PASS')
 }finally{
  await p.close()
  s.close();await stopped
 }
}
try{
 await scenario('timeout and guards',{timeout:80},async(p,s)=>{
  const status=await new Promise((resolve,reject)=>http.get(s.origin,{headers:{host:'invalid.example'}},r=>{r.resume();resolve(r.statusCode)}).on('error',reject))
  assert.equal(status,403)
  await p.locator('[data-op=init]').click()
  await p.getByText(/Execution timed out/).waitFor()
  assert.equal(await p.locator('#gate').innerText(),'Gate closed')
  const result=await p.evaluate(async()=>{
   const headers={'content-type':'application/json','x-ef-session':sessionStorage.efLocal}
   const job=(await (await fetch('/api/status',{method:'POST',headers})).json()).job
   return (await fetch('/api/init',{method:'POST',headers:{...headers,'x-ef-request':job}})).status
  })
  assert.equal(result,409)
  await p.screenshot({path:join(dir,'timeout.png'),fullPage:true})
 })
 await scenario('expiry',{ttl:3000},async p=>{
  await p.locator('#retryLive').waitFor({timeout:18000})
  assert.equal(await p.locator('#connection').innerText(),'Disconnected')
  assert.equal(await p.locator('#gate').innerText(),'Gate closed')
 })
 await scenario('server loss',{},async(p,s)=>{
  s.close()
  await p.locator('#retryLive').waitFor({timeout:18000})
  assert.equal(await p.locator('#gate').innerText(),'Gate closed')
 })
}finally{await browser.close()}
