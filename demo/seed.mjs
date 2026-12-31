// Build time only. No request input and no imported user files.
import fs from 'node:fs'
import {resolve,join} from 'node:path'
import {spawnSync} from 'node:child_process'
import assert from 'node:assert/strict'
import {source} from '../live/fixture.mjs'
import {scenarios} from './scenarios.mjs'
const root=resolve(process.argv[2]), jar=resolve(process.argv[3])
fs.mkdirSync(root)
for(const [key,expected] of Object.entries(scenarios)){
  const cwd=join(root,key), file=path=>join(cwd,path)
  fs.mkdirSync(file('src/test/java/parcel'),{recursive:true})
  function execute(exe,args){
    const r=spawnSync(exe,args,{cwd,encoding:'utf8',timeout:155000,windowsHide:true})
    if(r.error)throw r.error
    assert.ok(Number.isInteger(r.status))
    return r
  }
  function git(...args){
    const r=execute('git',args)
    assert.equal(r.status,0,r.stderr)
    return r.stdout.trim()
  }
  function cli(op,...args){
    const r=execute('java',['-Xmx192m','-jar',jar,op,...args,'--json'])
    const j=JSON.parse(r.stdout)
    assert.equal(j.operation,op)
    assert.equal(r.status,j.gate==='BLOCK'||j.status==='QUARANTINED'?1:0)
    return j
  }
  git('init','--quiet','--template=','-b','main')
  git('config','user.name','Synthetic fixture')
  git('config','user.email','fixture@example.invalid')
  git('config','core.autocrlf','false')
  for(const name of ['pom.xml','ef-suite.json'])fs.copyFileSync('live/template/'+name,file(name))
  fs.writeFileSync(file('.gitignore'),'.evidenceflow/\ntarget/\n')
  const test=file('src/test/java/parcel/FeeTest.java')
  fs.writeFileSync(test,source(key==='fail'||key==='skip'?key:'pass'))
  git('add','.')
  git('commit','-qm','Controlled fee example')
  assert.equal(cli('init').status,'INITIALIZED')
  let replay=null
  if(key!=='missing'){
    const r=cli('run')
    assert.equal(r.verdict,['fail','skip'].includes(key)?expected:'PASS',JSON.stringify(r.findings))
    const attempt=file('.evidenceflow/attempts/00000001')
    const report=join(attempt,'reports/TEST-parcel.FeeTest.xml')
    if(key==='stale')git('commit','--allow-empty','-qm','New revision without a new run')
    if(key==='dirty')fs.appendFileSync(test,'// unsaved revision\n')
    if(key==='corrupt')fs.appendFileSync(report,' ')
    if(key==='duplicate'||key==='conflict'){
      const bundle=file('.evidenceflow/replay')
      fs.mkdirSync(join(bundle,'reports'),{recursive:true})
      fs.copyFileSync(report,join(bundle,'reports/TEST-parcel.FeeTest.xml'))
      fs.copyFileSync(join(attempt,'manifest.json'),join(bundle,'manifest.json'))
      if(key==='conflict')fs.appendFileSync(join(bundle,'manifest.json'),' ')
      replay=cli('import','.evidenceflow/replay').status
      assert.equal(replay,key==='duplicate'?'UNCHANGED':'QUARANTINED')
      assert.equal(cli('history').attemptCount,1)
    }
  }
  const x=cli('verify')
  assert.equal(x.verdict,expected)
  assert.equal(x.target,git('rev-parse','HEAD'))
  fs.writeFileSync(join(root,key+'.json'),JSON.stringify({head:x.target,replay}))
  console.log(key,x.verdict,x.gate)
}
