// Inspect a Docker save OCI archive locally. Never extract archive paths to disk.
import assert from 'node:assert/strict'
import {openSync,readSync,statSync,closeSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {gunzipSync,inflateRawSync} from 'node:zlib'

const [path,image,revision]=process.argv.slice(2)
assert.match(image,/^sha256:[a-f0-9]{64}$/)
assert.match(revision,/^[a-f0-9]{40}$/)
const digest=b=>'sha256:'+createHash('sha256').update(b).digest('hex')
const unsafe=/(?:[A-Z]:[\\/]Users[\\/]|gh[pousr]_[A-Za-z0-9]{25,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[A-Z0-9]{16}|-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|https?:\/\/[^\s/]{1,120}:[^\s/]{1,120}@|(?:password|api_key|access_token|registry_password)=["']?[A-Za-z0-9+/_-]{10,})/i
const forbidden=/(^|\/)(?:codex-evidence|n6-responses\.md|\.env(?:\..*)?|\.aws|\.npmrc|\.docker|\.ssh|id_rsa|.*\.pfx|.*\.jsonl|Vynk-Evidence-Test)(\/|$)/i
function screen(data,source){
  if(unsafe.test(data.toString('latin1')))throw Error('Sensitive pattern in '+source)
}
function checkPath(name){
  assert.ok(!name.startsWith('/')&&!name.includes('\\')&&!name.split('/').includes('..')&&!forbidden.test(name),'Unexpected archive path')
}
function entries(size,read,visit){
  let extended=''
  for(let pos=0;pos+512<=size;){
    const h=read(pos,512)
    if(h.every(x=>x===0))break
    const field=(i,n)=>h.toString('utf8',i,i+n).split('\0')[0]
    const len=parseInt(field(124,12).trim(),8)
    assert.ok(Number.isSafeInteger(len)&&len>=0&&pos+512+len<=size)
    const prefix=field(345,155),type=field(156,1)
    const name=extended||((prefix?prefix+'/':'')+field(0,100)).replace(/^\.\//,'')
    extended=''
    if(type==='L'||type==='x'){
      const meta=read(pos+512,len).toString()
      extended=type==='L'?meta.split('\0')[0]:meta.match(/^\d+ path=([^\n]+)/m)?.[1]||''
    }else visit(name,pos+512,len,type)
    pos+=512+Math.ceil(len/512)*512
  }
}
let jars=0,files=0,layers=0,attestations=0,runtimes=0,runtimeDigest
const provenanceSubjects=new Set()
function checkJar(data){
  const end=data.lastIndexOf(Buffer.from('504b0506','hex'))
  assert.ok(end>0)
  let pos=data.readUInt32LE(end+16),main=false,upload=false
  for(let i=0;i<data.readUInt16LE(end+10);i++){
    assert.equal(data.readUInt32LE(pos),0x02014b50)
    const length=data.readUInt16LE(pos+28),name=data.toString('utf8',pos+46,pos+46+length)
    checkPath(name)
    assert.ok(!/^(target|private|docs|src|\.git|node_modules)\/|Test\.class$/.test(name),'Unexpected JAR content')
    if(name==='verigate/Main.class')main=true
    if(name==='verigate/Upload.class')upload=true
    const local=data.readUInt32LE(pos+42),method=data.readUInt16LE(pos+10)
    const start=local+30+data.readUInt16LE(local+26)+data.readUInt16LE(local+28)
    const bytes=data.subarray(start,start+data.readUInt32LE(pos+20))
    assert.ok(method===0||method===8)
    const clear=method===8?inflateRawSync(bytes,{maxOutputLength:16777216}):bytes
    assert.equal(clear.length,data.readUInt32LE(pos+24))
    screen(clear,'runtime JAR')
    pos+=46+length+data.readUInt16LE(pos+30)+data.readUInt16LE(pos+32)
  }
  assert.ok(main&&upload)
  jars++
}
const fd=openSync(path,'r')
function read(pos,length){
  const b=Buffer.alloc(length)
  for(let n=0;n<length;){
    const count=readSync(fd,b,n,length-n,pos+n)
    assert.ok(count>0)
    n+=count
  }
  return b
}
const objects=new Map()
entries(statSync(path).size,read,(name,pos,len)=>{
  checkPath(name)
  if(len){assert.ok(!objects.has(name));objects.set(name,[pos,len])}
})
function blob(id){
  assert.match(id,/^sha256:[a-f0-9]{64}$/)
  const loc=objects.get('blobs/sha256/'+id.slice(7))
  assert.ok(loc,'Missing OCI descriptor')
  const data=read(...loc)
  assert.equal(digest(data),id)
  return data
}
function inspect(id){
  const raw=blob(id)
  screen(raw,'OCI metadata')
  const obj=JSON.parse(raw)
  if(obj.manifests){
    for(const m of obj.manifests)inspect(m.digest)
    return
  }
  const config=blob(obj.config.digest)
  screen(config,'configuration and history')
  const c=JSON.parse(config)
  if(obj.layers.some(l=>l.mediaType.includes('in-toto'))){
    for(const l of obj.layers){
      const att=blob(l.digest)
      screen(att,'attestation')
      const statement=JSON.parse(att)
      assert.ok(statement.predicateType&&statement.subject?.length)
      if(statement.predicateType.startsWith('https://slsa.dev/provenance/')){
        for(const subject of statement.subject)provenanceSubjects.add('sha256:'+subject.digest.sha256)
      }
      attestations++
    }
    return
  }
  assert.equal(c.os,'linux')
  assert.equal(c.architecture,'amd64')
  assert.equal(c.config.User,'10001:0')
  assert.equal(c.config.Labels['org.opencontainers.image.revision'],revision)
  assert.ok(!c.config.Env.some(v=>/^[^=]*(token|password|secret|credential|api_key)[^=]*=/i.test(v)))
  runtimes++
  runtimeDigest=id
  assert.ok(obj.layers.length>0)
  for(const l of obj.layers){
    const data=blob(l.digest)
    const tar=data[0]===31&&data[1]===139?gunzipSync(data,{maxOutputLength:768*1024*1024}):data
    assert.equal(digest(tar),c.rootfs.diff_ids[layers])
    entries(tar.length,(p,n)=>tar.subarray(p,p+n),(name,p,n)=>{
      checkPath(name)
      if(!n)return
      files++
      if(name.startsWith('app/')){
        assert.match(name,/^app\/(?:fixtures\/|demo\/|frontend\/|verigate\.jar$|LICENSE$|NOTICE$)/)
        const bytes=tar.subarray(p,p+n)
        if(name==='app/verigate.jar')checkJar(bytes)
        else screen(bytes,'application layer')
      }
    })
    layers++
  }
}
screen(read(...objects.get('index.json')),'index')
inspect(image)
closeSync(fd)
assert.equal(runtimes,1)
assert.equal(jars,1)
assert.ok(attestations>0,'Missing build attestation')
assert.deepEqual(provenanceSubjects,new Set([runtimeDigest]),'Provenance subject mismatch')
console.log(JSON.stringify({image,revision,runtimeDigest,runtimes,layers,files,jars,attestations}))
