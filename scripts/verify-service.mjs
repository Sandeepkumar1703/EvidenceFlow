// Explicit synthetic checks only. No local files or authentication are sent.
import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
import {scenarios} from '../demo/scenarios.mjs'

const [mode,origin,version='candidate']=process.argv.slice(2)
const production=mode==='production'
assert.ok(['demo','production'].includes(mode))
const hosted=origin===(production?'https://verigate-production.onrender.com':'https://evidenceflow-9onp.onrender.com')
assert.ok(hosted||/^http:\/\/127\.0\.0\.1:[1-9][0-9]{3,4}$/.test(origin))
const title=production?'VeriGate':'VeriGate-Demo'
async function request(path,status=200,options={}){
  const res=await fetch(origin+path,{redirect:'error',signal:AbortSignal.timeout(100000),...options})
  assert.equal(res.status,status,path+' HTTP '+res.status)
  assert.match(res.headers.get('content-security-policy')||'',/default-src 'none'/)
  assert.equal(res.headers.get('x-content-type-options'),'nosniff')
  assert.equal(res.headers.get('x-frame-options'),'DENY')
  assert.equal(res.headers.get('access-control-allow-origin'),null)
  return res
}
const post={method:'POST',headers:{Origin:origin,'X-VeriGate':'verify'}}
assert.equal((await (await request('/ready')).json()).status,'ready')
for(const path of ['/','/project']){
  const html=await (await request(path)).text()
  assert.ok(html.includes('<title>'+title+'</title>'))
  assert.ok(html.includes('Software Release Assurance Platform'))
  assert.ok(html.includes('class="brand-name">VeriGate'))
  const project=production||path==='/project'
  assert.equal(html.includes('id="review"'),project)
  assert.equal(html.includes('id="case"'),!project)
  assert.equal(html.includes('Try Demo'),!production&&project)
}
console.log(mode,'ready, routes, title, branding and headers OK')
for(const path of ['/verigate.jar','/live/server.mjs','/api/status'])await request(path,404)
if(production){
  for(const path of ['/app.js','/demo.css'])await request(path,404)
  await request('/verify/pass',404,post)
  console.log('Production demo access denied')
}
const xml=Buffer.from('<testsuite tests="1" failures="0" errors="0" skipped="0"><testcase classname="Example" name="works"/></testsuite>')
const name='TEST-Example.xml',repository='https://github.com/example/synthetic',branch='main',target='a'.repeat(40)
const manifest={version:1,repository,branch,commit:target,exit:0,reports:[{path:'reports/'+name,bytes:xml.length,sha256:createHash('sha256').update(xml).digest('hex')}]}
const required=['Example#works']
const body=JSON.stringify({project:'Synthetic',repository,branch,target,required,manifest:Buffer.from(JSON.stringify(manifest)).toString('base64'),files:[{name,base64:xml.toString('base64')}]})
const result=await (await request('/api/review',200,{...post,headers:{...post.headers,'Content-Type':'application/json'},body})).json()
assert.equal(result.verdict,'CONSISTENT')
assert.equal(result.gate,'BLOCK')
assert.equal(result.provenance,'UNAUTHENTICATED_UPLOAD')
assert.equal(result.tested,target)
assert.equal(result.target,target)
assert.deepEqual(result.required,required)
if(version!=='baseline')assert.deepEqual(result.observed,required)
assert.deepEqual(result.summary,{required:1,observed:1,executed:1,passed:1,failed:0,errors:0,skipped:0,missing:0,undeclared:0,requiredExecuted:1,requiredSkipped:0,coverageBasisPoints:10000})
console.log(mode,result.verdict,result.gate,result.provenance,'100% synthetic coverage, observed IDs:',Array.isArray(result.observed))
if(!production&&hosted){
  for(const [key,expected] of Object.entries(scenarios)){
    const x=await (await request('/verify/'+key,200,post)).json()
    assert.equal(x.verdict,expected)
    assert.equal(x.gate,expected==='PASS'?'ALLOW':'BLOCK')
    if(key==='duplicate')assert.equal(x.replay,'UNCHANGED')
    if(key==='conflict')assert.equal(x.replay,'QUARANTINED')
    console.log(key,x.verdict,x.gate)
  }
}
