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
  for(const [path,expected] of [['/api/review',504],['/verify/pass',504],['/api/review',429]]){
    const res=await fetch(origin+path,{
      method:'POST',
      headers:{origin,'X-EvidenceFlow':'verify','Content-Type':'application/json'},
      body:path==='/api/review'?'{}':undefined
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
