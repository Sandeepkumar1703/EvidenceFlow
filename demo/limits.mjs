import {createDemo} from './server.mjs'
import assert from 'node:assert/strict'
import {once} from 'node:events'
import {resolve} from 'node:path'

const app=createDemo({
  root:resolve(process.argv[2]),
  jar:resolve(process.argv[3]),
  limit:2,
  timeout:1
})

app.server.listen(0,'127.0.0.1')
await once(app.server,'listening')

const origin='http://127.0.0.1:'+app.server.address().port

try{
  for(const expected of [504,504,429]){
    const res=await fetch(origin+'/verify/pass',{
      method:'POST',
      headers:{origin,'X-EvidenceFlow':'verify'}
    })

    const body=await res.json()

    console.log(`Expected HTTP ${expected}, received HTTP ${res.status}`)

    assert.equal(res.status,expected)
    assert.equal(body.gate,undefined)
  }

  assert.equal((await fetch(origin+'/health')).status,200)
  console.log('Timeout releases slot after process exit, rate limit and health OK')
}finally{
  app.close()
}