import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'
import {server} from './preview.mjs'
import {writeFileSync,readFileSync} from 'node:fs'
await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve))
const url='http://127.0.0.1:'+server.address().port
let browser
import {pathToFileURL} from 'node:url'
const errors=[],issues=[]
try{
 browser=await chromium.launch({channel:'msedge',headless:true,args:['--disable-background-networking']})
 for(const [width,height] of [[1440,960],[390,844],[320,750],[768,1024],[1024,768]]){
 const page=await browser.newPage({viewport:{width,height},isMobile:width<=390,hasTouch:width<=390})
 page.setDefaultTimeout(12000)
 page.on('console',m=>{if(m.type()==='error')errors.push(m.text())})
 page.on('pageerror',e=>errors.push(e.message))
 page.on('response',r=>{if(r.status()!==200)errors.push(r.url())})
 await page.route('**/*',r=>{if(new URL(r.request().url()).origin===url)return r.continue();errors.push(r.request().url());return r.abort()})
 assert.equal((await page.goto(url)).status(),200)
 await page.waitForSelector('.gate')
 await page.waitForTimeout(350)
 if(width===1440||width===390){
 await page.screenshot({path:'../review/'+width+'.png',fullPage:true})
 await page.screenshot({path:'../review/top'+width+'.png'})
 }
 const check=async()=>assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),String(width))
 await check()
 const revisions=page.locator('.commit code')
 const originals=await revisions.allTextContents()
 await revisions.evaluateAll(nodes=>nodes.forEach(n=>n.textContent='a'.repeat(40)))
 assert.ok(await page.locator('#result').evaluate(e=>e.scrollWidth<=e.clientWidth), 'Full SHA clipped at '+width)
 await revisions.evaluateAll((nodes,text)=>nodes.forEach((n,i)=>n.textContent=text[i]),originals)
 if(width>390&&width<1440||width===320){await page.close();continue}
 const audit=async()=>{await page.evaluate(()=>Promise.all(document.getAnimations().map(a=>a.finished)))
 if(!await page.evaluate(()=>!!window.axe))await page.evaluate(readFileSync('../node_modules/axe-core/axe.min.js','utf8'))
 const v=await page.evaluate(async()=> (await axe.run(document,{runOnly:['wcag2a','wcag2aa','wcag21a','wcag21aa']})).violations.map(x=>[x.id,x.nodes.map(n=>n.target)]))
 if(v.length)issues.push([width,v])
 }
 await audit()
 for(const a of await page.locator('a:not(.event):not(.skip)').all()){
 const hash=await a.getAttribute('href')
 assert.equal(await page.locator(hash).count(),1)
 await a.click()
 await page.waitForURL(url+'/'+hash)
 }
 await page.locator('.skip').focus();await page.keyboard.press('Enter');await page.waitForURL(url+'/#demo')
 for(const v of ['PASS','FAILED','STALE','INCOMPLETE','DIRTY_WORKTREE','INTEGRITY_FAILURE','MISSING','UNAVAILABLE']){
 const b=page.getByRole('button',{name:v,exact:true})
 await b.click()
 assert.equal(await b.getAttribute('aria-pressed'),'true')
 assert.equal(await page.locator('.status strong').innerText(),v)
 assert.equal(await page.locator('.gate').innerText(),'Test gate · '+(v==='PASS'?'ALLOW':'BLOCK'))
 await check()
 const [target,tested,counts]={
 PASS:['7c6e434','7c6e434','4 passed · 0 skipped'],
 FAILED:['65473c7','65473c7','3 passed · 1 failed'],
 STALE:['09cabb0','7c6e434','4 passed · 0 skipped'],
 INCOMPLETE:['eb32437','eb32437','3 passed · 1 skipped'],
 DIRTY_WORKTREE:['eb32437','eb32437','4 passed · 0 skipped'],
 INTEGRITY_FAILURE:['eb32437','eb32437','Untrusted'],
 MISSING:['eb32437','None','No attempt'],
 UNAVAILABLE:['Unknown','Unknown','Unknown']
 }[v]
 assert.deepEqual(await revisions.allTextContents(),[target,tested])
 assert.equal(await page.locator('#result dd').nth(4).innerText(),counts)
 const historical=['PASS','FAILED','STALE'].includes(v)
 assert.match(await page.locator('.body>small').innerText(),historical?/^Historical replay/:/^Simulated scenario/)
 assert.equal(await page.locator('button[aria-pressed=true]').count(),1)
 if(v==='STALE'){
 await page.waitForTimeout(320)
 await page.locator('.board').screenshot({path:'../review/stale'+width+'.png'})
 }
 if(v==='INTEGRITY_FAILURE')await audit()
 }
 for(const [k,alias] of ['E1','E1','E3','E4','E5'].entries()){
 await page.locator('.event').nth(k).click()
 assert.ok((await page.locator('dd').nth(2).innerText()).startsWith(alias))
 }
 await page.locator('#retry').click()
 assert.equal(await page.locator('.status strong').innerText(),'INCOMPLETE')
 for(const s of await page.locator('summary').all()){
 const d=s.locator('..'),old=await d.evaluate(x=>x.open)
 await s.click();assert.notEqual(await d.evaluate(x=>x.open),old)
 }
 await page.close()
 console.log(width,'interactions complete')
 }
 const local=await browser.newPage()
 await local.goto(pathToFileURL('../review/upload/index.html').href)
 await local.getByRole('button',{name:'MISSING'}).click({timeout:5000})
 assert.match(await local.locator('.gate').innerText(),/BLOCK/)
 await local.close()
 for(const path of ['/private','/.env','/.git/config','/package.json','/app.ts','/backend/target/verigate.jar','/backend/pom.xml'])assert.equal((await fetch(url+path)).status,404)
 console.log(JSON.stringify({errors,issues}))
 assert.deepEqual(errors,[]);assert.deepEqual(issues,[])
 console.log('All checks passed')
}finally{await browser?.close();server.close()}
