// Local and CI only. Synthetic upload and isolated browser contexts.
import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
import {chromium} from 'playwright-core'
import {readFileSync} from 'node:fs'

const origin='http://127.0.0.1:'+Number(process.argv[2]||10000)
const repository='https://github.com/example/orders',branch='main',target='a'.repeat(40)
const xml=Buffer.from('<testsuite tests="1" failures="0" errors="0" skipped="0"><testcase classname="OrderTest" name="total"/></testsuite>')
const name='TEST-OrderTest.xml'
const manifest=Buffer.from(JSON.stringify({version:1,repository,branch,commit:target,exit:0,
  reports:[{path:'reports/'+name,bytes:xml.length,sha256:createHash('sha256').update(xml).digest('hex')}]}))
const headers={Origin:origin,'X-VeriGate':'verify','Content-Type':'application/json'}
const send=(body,h=headers)=>fetch(origin+'/api/review',{method:'POST',headers:h,body})
assert.equal((await send('x'.repeat(1048577))).status,413)
assert.equal((await send('{}',{...headers,Origin:'https://example.invalid'})).status,403)
assert.equal((await send('{}',{...headers,'Content-Type':'text/plain'})).status,415)
const payload={repository,branch,target,project:'Orders',required:['OrderTest#total'],
  manifest:manifest.toString('base64'),files:[{name,base64:xml.toString('base64')}]}
assert.equal((await send(JSON.stringify({...payload,manifest:Buffer.from('{}').toString('base64')}))).status,422)
const changed=await send(JSON.stringify({...payload,files:[{name,base64:'YQ=='}]}))
assert.equal((await changed.json()).verdict,'INTEGRITY_FAILURE')
const browser=await chromium.launch({channel:process.platform==='win32'?'msedge':'chrome',args:['--disable-background-networking']})
try{
  const page=await browser.newPage()
  const errors=[]
  page.on('pageerror',e=>errors.push(e.message))
  await page.route('**/*',route=>{
    const url=new URL(route.request().url())
    if(url.origin===origin)return route.continue()
    if(url.href==='https://api.github.com/repos/example/orders/branches/main')
      return route.fulfill({json:{name:branch,commit:{sha:target}},headers:{'access-control-allow-origin':'*'}})
    return route.abort()
  })
  await page.goto(origin+'/project')
  for(const [key,text] of Object.entries({project:'Orders',repo:repository,branch,target,required:'OrderTest#total'}))
    await page.fill('#'+key,text)
  await page.click('#lookup')
  await page.waitForFunction(()=>document.querySelector('#github').textContent.startsWith('Matches'))
  await page.setInputFiles('#xml',{name,mimeType:'application/xml',buffer:xml})
  await page.setInputFiles('#manifest',{name:'evidence.json',mimeType:'application/json',buffer:manifest})
  await page.focus('#submit')
  await page.keyboard.press('Enter')
  await page.waitForFunction(()=>document.querySelector('#notice').textContent.startsWith('Review complete'),null,{timeout:75000})
  assert.equal(await page.locator('#result .verdict').innerText(),'CONSISTENT')
  assert.equal(await page.locator('#result .gate').innerText(),'BLOCK')

  const resultText=await page.innerText('#result')
  const expectedMetrics={
    Required:1,
    Observed:1,
    Executed:1,
    Passed:1,
    Failed:0,
    Errors:0,
    Skipped:0,
    Missing:0,
    Undeclared:0
  }

  for(const [label,count] of Object.entries(expectedMetrics)){
    assert.match(
      resultText,
      new RegExp('(?:^|\\n)'+label+'\\s*\\n'+count+'(?:\\n|$)'),
      'Incorrect dashboard metric: '+label
    )
  }

  assert.ok(resultText.includes('Required execution coverage: 100.00%'))
  assert.ok(resultText.includes('Independent execution proof is still required.'))
  const download=page.waitForEvent('download')
  await page.click('#save')
  const report=JSON.parse(readFileSync(await (await download).path()))
  assert.equal(report.gate,'BLOCK')
  assert.equal(report.verdict,'CONSISTENT')
  assert.deepEqual(report.observed, payload.required)
  assert.deepEqual(report.required, payload.required)
  for(const label of ['Required test identities','Observed test identities']){
    const group=page.locator('#result details').filter({hasText:label})
    assert.equal(await group.count(),1)
    await group.locator('summary').click()
    assert.equal(await group.locator('li').innerText(),'OrderTest#total')
  }
  await page.click('a.brand')
  assert.equal(await page.locator('#reviews button').count(),1)
  assert.deepEqual(report.summary,{
    required:1,
    observed:1,
    executed:1,
    passed:1,
    failed:0,
    errors:0,
    skipped:0,
    missing:0,
    undeclared:0,
    requiredExecuted:1,
    requiredSkipped:0,
    coverageBasisPoints:10000
  })
  assert.equal(report.provenance,'UNAUTHENTICATED_UPLOAD')
  assert.equal(report.target,target)
  assert.equal(report.files,undefined)
  await page.evaluate(readFileSync('node_modules/axe-core/axe.min.js','utf8'))
  for(const width of [1280,320]){
    await page.setViewportSize({width,height:800})
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'Horizontal overflow at '+width)
    const issues=await page.evaluate(async()=> (await axe.run(document,{runOnly:['wcag2a','wcag2aa','wcag21a','wcag21aa']})).violations.map(v=>[v.id,v.nodes.map(n=>n.target)]))
    assert.deepEqual(issues,[])
  }
  const other=await browser.newPage()
  await other.goto(origin+'/project')
  assert.equal(await other.locator('#reviews button').count(),0)
  await page.click('#clear')
  assert.equal(await page.locator('#reviews button').count(),0)
  assert.equal(await page.locator('#save').isVisible(),false)
  assert.deepEqual(errors,[])
  console.log('Upload limits, origin, invalid manifest, tampering, keyboard review, stubbed GitHub comparison, JSON download, accessibility, reflow and isolation passed')
}finally{await browser.close()}
