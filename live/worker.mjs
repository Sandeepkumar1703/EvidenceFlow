import fs from 'node:fs'
import {join,resolve,basename} from 'node:path'
import {spawnSync} from 'node:child_process'
import {randomUUID} from 'node:crypto'
import {root,jar,pin,hash,sha,git,java,check,regular,operations} from './config.mjs'
const base=process.cwd(), op=process.argv[2],audit=process.argv[3]==='audit'
const state=join(base,'active.json'),test='src/test/java/parcel/FeeTest.java'
const template=f=>fs.readFileSync(join(root,'live/template',f))
const pom=template('pom.xml'), policy=template('ef-suite.json')
const policy2=Buffer.from(policy.toString().replace('"requirementVersion": "1"','"requirementVersion": "2"'))
const keys=['above','below','boundary','negative']
function source(mode){
 return 'package parcel;\nimport org.junit.jupiter.api.*;\npublic class FeeTest {\n'+
 ' int fee(int grams){ if(grams<0) throw new IllegalArgumentException(); return grams'+(mode==='fail'?'<':'<=')+'1000 ? '+(mode==='multiple'?800:500)+' : 800; }\n'+
 ' @Test void above(){ Assertions.assertEquals(800,fee(1001)); }\n'+
 ' @Test void below(){ Assertions.assertEquals(500,fee(999)); }\n'+
 (mode==='skip'?' @Disabled':'')+' @Test void boundary(){ Assertions.assertEquals(500,fee(1000)); }\n'+
 ' @Test void negative(){ Assertions.assertThrows(IllegalArgumentException.class,()->fee(-1)); }\n}\n'
}
let dir,store,meta,stage='Preparing',receipt='',lastRun
const path=f=>join(dir,f)
const phase=s=>{stage=s;process.send({phase:s})}
function command(file,args){
 const r=spawnSync(file,args,{cwd:dir,windowsHide:true,encoding:'utf8',maxBuffer:1024*1024,timeout:file===git?15000:0})
 if(audit&&r.status!==0&&file===git)console.error(r.stderr)
 check(!r.error&&Number.isInteger(r.status))
 return r
}
function g(...args){
 const r=command(git,['-c','core.hooksPath=NUL',...args])
 check(r.status===0);return r.stdout.trimEnd()
}
function save(){
 const tmp=state+'.'+randomUUID()
 fs.writeFileSync(tmp,JSON.stringify(meta),{flag:'wx'});fs.renameSync(tmp,state)
}
function commandBlob(f){
 const r=spawnSync(git,['cat-file','blob','HEAD:'+f],{cwd:dir,windowsHide:true,timeout:15000,maxBuffer:65536})
 check(r.status===0)
 return r.stdout
}
function inspect(){
 regular(dir);regular(path('.git'));regular(path('.git/config'));regular(store)
 check(hash(path('.git/config'))===meta.config)
 for(const f of ['.git/hooks','.git/objects/info/alternates','.git/info/attributes','.git/modules','.git/refs/replace','.git/commondir','.git/worktrees'])check(!fs.existsSync(path(f))||fs.lstatSync(path(f)).isDirectory()&&!fs.readdirSync(path(f)).length)
 let bytes=0,count=0
 function walk(d){
  for(const n of fs.readdirSync(d)){
   const f=join(d,n),s=regular(f)
   check(++count<6000&&(bytes+=s.size)<64*1024*1024)
   if(s.isDirectory())walk(f)
  }
 }
 walk(dir)
 check(resolve(g('rev-parse','--show-toplevel'))===dir&&g('rev-parse','HEAD')===meta.head)
 const files={'pom.xml':pom,'ef-suite.json':meta.version===2?policy2:policy,'.gitignore':'.evidenceflow/\ntarget/\n',[test]:source(meta.mode)}
 const tree=g('ls-tree','-r','HEAD').split('\n')
 check(tree.length===Object.keys(files).length)
 for(const [f,data] of Object.entries(files)){
  check(hash(path(f))===sha(f===test&&meta.dirty?data+'// local edit\n':data))
  check(tree.includes('100644 blob '+meta.blobs[f]+'\t'+f))
  check(sha(commandBlob(f))===sha(data))
 }
}
function commit(mode,label){
 phase('Creating a controlled Git revision')
 fs.writeFileSync(path(test),source(mode))
 fs.writeFileSync(path('ef-suite.json'),meta.version===2?policy2:policy)
 g('add','--','.gitignore','ef-suite.json','pom.xml',test)
 g('commit','-qm',label,'--allow-empty')
 meta.head=g('rev-parse','HEAD');meta.mode=mode;meta.dirty=false
 meta.blobs=Object.fromEntries(['pom.xml','ef-suite.json','.gitignore',test].map(f=>[f,g('rev-parse','HEAD:'+f)]))
 save()
}
function cli(name,...args){
 phase(({run:'Running Maven and JUnit offline',history:'Checking stored evidence',gate:'Evaluating the test gate',verify:'Verifying the checkout',init:'Registering the suite',import:'Checking the evidence bundle',export:'Writing a private review summary'})[name])
 check(hash(jar)===pin)
 const result=command(java,['-Xmx256m','-XX:ActiveProcessorCount=2','-jar',jar,name,...args,'--json'])
 const x=JSON.parse(result.stdout)
 check(x.version===1&&x.operation===name&&[0,1,3].includes(result.status))
 if(audit)fs.appendFileSync(join(base,'cli.jsonl'),JSON.stringify({op,code:result.status,x})+'\n')
 if(['gate','verify','run'].includes(name)){
  const pass=x.verdict==='PASS'
  check(result.status===(pass?0:x.verdict==='UNAVAILABLE'?3:1)&&x.gate===(pass?'ALLOW':'BLOCK'))
  if(pass)check(x.target===meta.head&&x.tested===x.target&&x.runnerExit===0&&x.results.passed.length===4&&keys.every(k=>x.results.passed.includes('parcel.FeeTest#'+k))&&['errors','failed','skipped'].every(k=>!x.results[k].length))
  if(name==='run')lastRun=x
 }
 if(name==='history')check(result.status===0&&x.status==='LISTED'&&x.history.length<=50)
 if(name==='init')check(result.status===0&&x.status==='INITIALIZED')
 return x
}
function init(){
 meta={id:randomUUID(),version:1,dirty:false}
 dir=join(base,meta.id);store=path('.evidenceflow')
 fs.mkdirSync(dir)
 g('init','--quiet','--template=')
 for(const [k,v] of [['user.name','Local QA'],['user.email','qa@example.invalid'],['core.autocrlf','false']])g('config',k,v)
 meta.config=hash(path('.git/config'))
 fs.mkdirSync(path('src/test/java/parcel'),{recursive:true})
 fs.writeFileSync(path('.gitignore'),'.evidenceflow/\ntarget/\n')
 fs.writeFileSync(path('pom.xml'),pom)
 commit('pass','Initialize parcel fee suite')
 cli('init')
}
const attempt=n=>{check(Number.isInteger(n)&&n>0&&n<=50);return join(store,'attempts',String(n).padStart(8,'0'))}
function restore(){
 if(meta.dirty){fs.writeFileSync(path(test),source(meta.mode));meta.dirty=false;save()}
}
function run(){
 restore();inspect()
 check(fs.readdirSync(join(store,'attempts')).length<50)
 return cli('run')
}
function baseline(){
 restore()
 let current=cli('verify')
 if(current.verdict!=='PASS'){commit('pass','Prepare clean baseline');current=run()}
 check(current.verdict==='PASS')
 return attempt(current.sequence)
}
const report='reports/TEST-parcel.FeeTest.xml'
function mutate(){
 if(['init','missing'].includes(op)){init();return}
 regular(state);meta=JSON.parse(fs.readFileSync(state,'utf8'))
 check(/^[a-f0-9-]{36}$/.test(meta.id)&&[1,2].includes(meta.version)&&['pass','fail','multiple','skip'].includes(meta.mode))
 dir=join(base,meta.id);store=path('.evidenceflow')
 inspect()
 if(op==='run')run()
 if(['pass','fail','multiple','skip','recover'].includes(op)){commit(op==='recover'?'pass':op,'Scenario '+op);run()}
 if(['stale','dirty','corrupt','policy','interrupt','delete','invalid','conflict','changed'].includes(op)){
  const d=baseline()
  if(op==='stale')commit(meta.mode,'Empty revision')
  if(op==='changed')commit('fail','Change fee boundary')
  if(op==='policy'){meta.version=meta.version===1?2:1;commit(meta.mode,'Change policy version')}
  if(op==='dirty'){fs.appendFileSync(path(test),'// local edit\n');meta.dirty=true;save()}
  if(['corrupt','delete','interrupt'].includes(op)){
   const f=join(d,op==='interrupt'?'end.json':report)
   fs.renameSync(f,join(base,'held-'+randomUUID()))
   if(op==='corrupt')fs.writeFileSync(f,'<changed/>',{flag:'wx'})
  }
 }
 if(['import','invalid','conflict'].includes(op)){
  const current=cli('verify')
  check(current.verdict==='PASS')
  const d=attempt(current.sequence),bundle=join(store,'bundle-'+randomUUID())
  fs.mkdirSync(join(bundle,'reports'),{recursive:true})
  let raw=fs.readFileSync(join(d,'manifest.json'),'utf8'),xml=fs.readFileSync(join(d,report))
  if(op==='invalid'){
   const m=JSON.parse(raw);xml=Buffer.from('<testsuite>')
   m.artifacts[0].sha256=sha(xml);m.artifacts[0].bytes=xml.length;raw=JSON.stringify(m)
  }
  fs.writeFileSync(join(bundle,'manifest.json'),raw+(op==='conflict'?' ':''))
  fs.writeFileSync(join(bundle,report),xml)
  const result=cli('import','.evidenceflow/'+basename(bundle))
  check(['UNCHANGED','QUARANTINED','REJECTED','BLOCKED'].includes(result.status))
  receipt='Import · '+result.status+(op==='invalid'?' · malformed XML rejected':'')
  check(op==='import'?result.status==='UNCHANGED':result.verdict===(op==='conflict'?'CONFLICTING_EVIDENCE':'INVALID_EVIDENCE'))
 }
 if(op==='export'){
  const name='review-'+randomUUID()+'.json',r=cli('export',name)
  check(['EXPORTED','EXPORTED_BLOCKED'].includes(r.status)&&r.releaseApproval==='NOT_GRANTED')
  receipt='Private export · '+name+' · '+r.status+' · no release approval'
 }
}
const id=x=>{if(x===null)return null;check(/^[a-f0-9-]{36}$/.test(x));return x}
const revision=x=>{if(x===null)return null;check(/^[a-f0-9]{40}$/.test(x));return x}
const word=x=>{check(typeof x==='string'&&/^[A-Z_]{2,50}$/.test(x));return x}
function counts(r){
 if(!r)return null
 return ['passed','failed','errors','skipped'].map(k=>{check(Array.isArray(r[k])&&r[k].length<=4);return r[k].length})
}
function snapshot(){
 const v=op==='verify'?cli('verify'):null
 const h=cli('history','--limit','50'),x=cli('gate')
 check(x.target===meta.head&&x.target===h.target&&h.currentVerdict===x.verdict&&x.runId===h.runId&&x.scope.requirementId==='FEE-1'&&x.scope.requirementVersion===String(meta.version)&&x.scope.suiteId==='parcel-fee')
 for(const prior of [v,lastRun])if(prior&&(!lastRun||['pass','fail','multiple','skip','recover','run'].includes(op)))check(prior.verdict===x.verdict&&prior.runId===x.runId)
 const history=h.history.map(a=>{
  check(Number.isInteger(a.sequence)&&a.sequence>0&&a.sequence<=50)
  return {sequence:a.sequence,id:id(a.evidenceId),revision:revision(a.revision),integrity:word(a.integrity),outcome:word(a.recordedOutcome??'UNKNOWN'),verification:word(a.verification),counts:counts(a.results)}
 })
 const record=h.history.find(a=>a.evidenceId===x.runId)
 const policyHash=hash(path('ef-suite.json'))
 let duration=null,digest=null
 if(record?.integrity==='MATCH'&&record.endedAt){
  const d=attempt(record.sequence),f=join(d,'manifest.json')
  const end=JSON.parse(fs.readFileSync(join(d,'end.json'))),m=JSON.parse(fs.readFileSync(f))
  check(end.manifestSha256===hash(f)&&end.evidenceId===m.evidenceId&&m.evidenceId===x.runId)
  duration=m.execution.elapsedMs;check(Number.isSafeInteger(duration)&&duration>=0)
  digest=hash(f)
 }
 if(x.gate==='ALLOW')check(record?.selected&&record.integrity==='MATCH'&&record.policySha256===policyHash&&digest&&record.revision===x.target&&record.verification==='PASS')
 const findings=Object.values(x.findings).flat().map(f=>word(f.split(' ')[0]))
 return {fixture:meta.id,verdict:word(x.verdict),gate:x.gate,target:revision(x.target),tested:revision(x.tested),runId:id(x.runId),counts:counts(x.results),duration,digest,policyHash,version:meta.version,history,findings,receipt,observed:new Date().toISOString()}
}
try{
 check(operations.includes(op)&&sha(pom)==='6ae77141123b6b5a20a57acb4f81affc5c16298d474ec290dd2570c7ca58cfd9'&&sha(policy)==='1aa60690b57646bed25e9d3de34432f371c57e5767639283e8dc582ecbdcb0f2')
 mutate()
 process.send({data:snapshot()})
}catch(e){
 if(audit)console.error(stage,e.stack)
 process.send({error:stage})
}
