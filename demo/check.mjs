// Exercise only the local test service. No deployment or external HTTP requests.
import assert from 'node:assert/strict'
import {scenarios} from './scenarios.mjs'
const origin='http://127.0.0.1:'+Number(process.argv[2]||10000)
const headers={Origin:origin,'X-VeriGate':'verify'}
const post=(k,h=headers,body)=>fetch(origin+'/verify/'+k,{method:'POST',headers:h,body})
for(const path of ['/','/app.js','/style.css','/demo.css','/mark.svg','/health','/ready']){
  const r=await fetch(origin+path)
  assert.equal(r.status,200)
  assert.match(r.headers.get('content-security-policy'),/default-src 'none'/)
  assert.equal(r.headers.get('access-control-allow-origin'),null)
  assert.equal(r.headers.get('set-cookie'),null)
  assert.ok((await r.text()).length)
}
for(const path of ['/.git/config','/fixtures/pass/.git/config','/api/status','/history','/verify/pass','/verigate.jar','/live/server.mjs','/app.js?bad']){
  assert.equal((await fetch(origin+path)).status,404,path)
}
for(const key of ['run','pass?repo=x','pass%00','%2e%2e%2fprivate','pass;bad','__proto__','pass/'])assert.equal((await post(key)).status,404)
assert.equal((await post('pass',{})).status,403)
assert.equal((await post('pass',{...headers,Origin:'https://other.invalid'})).status,403)
assert.equal((await post('pass',headers,'x')).status,413)
const pair=await Promise.all([post('pass'),post('pass')])
assert.deepEqual(pair.map(r=>r.status).sort(),[200,409])
for(const [key,verdict] of Object.entries(scenarios)){
  const start=performance.now(),res=await post(key),x=await res.json()
  console.log(key,res.status,x.verdict,x.gate,Math.round(performance.now()-start)+' ms')
  assert.equal(res.status,200)
  assert.equal(x.verdict,verdict)
  assert.equal(x.gate,verdict==='PASS'?'ALLOW':'BLOCK')
  assert.match(x.target,/^[0-9a-f]{40}$/)
  assert.doesNotMatch(JSON.stringify(x),/Users[\\/]|\/app\/|\.evidenceflow|repositoryId|runId|stacktrace/i)
  if(key==='pass'||key==='duplicate'){
    assert.equal(x.tested,x.target)
    assert.equal(x.runnerExit,0)
    assert.equal(x.cases.length,4)
    assert.ok(x.cases.every(c=>c.outcome==='passed'))
  }
  if(key==='stale')assert.notEqual(x.target,x.tested)
  if(key==='missing'||key==='corrupt')assert.equal(x.cases.length,0)
  if(key==='fail')assert.ok(x.cases.some(c=>c.outcome==='failed'))
  if(key==='skip')assert.ok(x.cases.some(c=>c.outcome==='skipped'))
  if(key==='duplicate')assert.equal(x.replay,'UNCHANGED')
  if(key==='conflict')assert.equal(x.replay,'QUARANTINED')
}
console.log('Public verification and HTTP controls passed')
