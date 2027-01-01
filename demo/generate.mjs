// Run from a clean Java project after a fresh Maven test run. No network or dependencies.
import {execFileSync} from 'node:child_process'
import {readdirSync,readFileSync,writeFileSync,lstatSync} from 'node:fs'
import {createHash} from 'node:crypto'
import assert from 'node:assert/strict'

const [repository,branch,commit,exit]=process.argv.slice(2)
assert.match(repository,/^https:\/\/github\.com\/[A-Za-z0-9][A-Za-z0-9-]{0,38}\/[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}$/)
assert.match(branch,/^[A-Za-z0-9_][A-Za-z0-9._/-]{0,127}$/)
assert.match(commit,/^[a-f0-9]{40}$/)
assert.match(exit,/^(0|[1-9][0-9]{0,2})$/)
assert.ok(Number(exit)<=255)
const git=(...args)=>execFileSync('git',args,{encoding:'utf8'}).trim()
assert.equal(git('rev-parse','HEAD'),commit,'HEAD changed')
assert.equal(git('status','--porcelain','--untracked-files=no'),'','Tracked changes detected')
const root='target/surefire-reports'
for(const dir of ['target',root])assert.ok(lstatSync(dir).isDirectory())
const names=readdirSync(root).filter(n=>n.endsWith('.xml')).sort()
assert.ok(names.length>=1&&names.length<=16,'Expected 1–16 Surefire XML files')
let total=0
const reports=names.map(name=>{
  assert.match(name,/^TEST-[A-Za-z0-9_$.-]+\.xml$/)
  const file=root+'/'+name,stat=lstatSync(file)
  assert.ok(stat.isFile()&&stat.size>0&&stat.size<=262144)
  total+=stat.size
  assert.ok(total<=524288)
  return {path:'reports/'+name,bytes:stat.size,sha256:createHash('sha256').update(readFileSync(file)).digest('hex')}
})
const json=JSON.stringify({version:1,repository,branch,commit,exit:Number(exit),reports},null,2)
writeFileSync('target/evidence.json',json,{flag:'wx'})
console.log('Review target/evidence.json and XML for sensitive data before sharing.')
