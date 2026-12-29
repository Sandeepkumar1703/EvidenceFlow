const el=(id:string)=>document.getElementById(id)!
const txt=(id:string,value:string|null)=>{el(id).textContent=value??'—'}
const scenarios=[
 ['pass','Passing tests','good'],['fail','Failing test','bad'],['stale','Stale revision','warn'],['skip','Required skip','warn'],
 ['missing','Missing evidence','other'],['dirty','Dirty checkout','warn'],['corrupt','Changed report','bad'],['recover','Recover & rerun','good']
]
const more=[['import','Import current bundle'],['export','Export summary'],['multiple','Two failures'],['changed','Change source'],['policy','Change policy'],['interrupt','Withhold completion'],['delete','Delete report'],['invalid','Import invalid XML'],['conflict','Import conflict']]
for(const [id,items] of [['scenarios',scenarios],['more',more]] as const){
 for(const [op,label,tone] of items){
  const b=document.createElement('button');b.dataset.op=op;b.textContent=label;b.className=tone||'';el(id).append(b)
 }
}
const actions=Array.from(document.querySelectorAll<HTMLButtonElement>('[data-op]'))
const token=(n:number)=>Array.from(crypto.getRandomValues(new Uint8Array(n)),b=>b.toString(16).padStart(2,'0')).join('')
const session=sessionStorage.efLocal??=token(32)
const wait=(ms:number)=>new Promise(r=>setTimeout(r,ms))
let active=false,initialized=false,latest='',online=false,watching=false
async function call(name:string,key=''){
 const response=await fetch('/api/'+name,{method:'POST',headers:{'Content-Type':'application/json','X-EF-Session':session,...(key?{'X-EF-Request':key}:{})},signal:AbortSignal.timeout(10000)})
 if(!response.ok)throw Error(String(response.status))
 return response.json()
}
function message(text:string,kind=''){
 txt('message',text);el('message').parentElement!.className='row message '+kind
}
function disable(busy:boolean){
 active=busy
 for(const b of actions)b.disabled=busy||(!initialized&&!['missing','init'].includes(b.dataset.op!))
 el('controls').setAttribute('aria-busy',String(busy))
}
function clear(label:string){
 txt('verdict',label);txt('gate','Gate closed');el('result').className='panel result other'
 for(const id of ['target','tested','facts','proof','reason','next','observed','historyList'])el(id).replaceChildren()
}
function offline(){
 online=false;clear('Unavailable');disable(true)
 txt('connection','Disconnected');el('connection').className='tag'
 message('Session expired or service unavailable. Check the local server and reconnect.','error')
 el('pair').hidden=true;el('retryLive').hidden=false
}
function fields(id:string,items:string[][]){
 el(id).replaceChildren()
 for(const [name,value] of items){
  const row=document.createElement('div'),label=document.createElement('dt'),data=document.createElement('dd')
  label.textContent=name;data.textContent=value;row.append(label,data);el(id).append(row)
 }
}
type Attempt={sequence:number,id:string,revision:string,integrity:string,outcome:string,verification:string,counts:number[]|null}
type Result={target:string,tested:string|null,verdict:string,gate:string,version:number,counts:number[]|null,duration:number|null,runId:string|null,
 fixture:string,history:Attempt[],policyHash:string,digest:string|null,observed:string,findings:string[],receipt:string}
const guidance:Record<string,string>={
 PASS:'Only this test gate is open. Human review is still required.',
 FAILED:'Inspect the failed cases. Recover & rerun commits the corrected fee rule.',
 STALE:'Run tests on the new revision. Earlier results belong to a different checkout.',
 DIRTY_WORKTREE:'Run tests to clear the controlled edit and capture a clean attempt.',
 MISSING:'Run tests to create the first evidence for this repository.',
 INCOMPLETE:'Complete all four required cases. Recover & rerun creates a fresh attempt.',
 INTEGRITY_FAILURE:'Preserve the discrepancy and capture fresh evidence with Recover & rerun.',
 CONFLICTING_EVIDENCE:'The selected identity has contradictory claims. Preserve them and start a fresh attempt.'
}
const totals=(c:number[]|null)=>c?c[0]+' passed · '+c[1]+' failed · '+c[2]+' errors · '+c[3]+' skipped':'No verified counts'
function render(x:Result){
 if(!x.target||!Array.isArray(x.history)||!['ALLOW','BLOCK'].includes(x.gate)||(x.verdict==='PASS')!==(x.gate==='ALLOW'))throw Error()
 txt('verdict',x.verdict);txt('gate','Test gate · '+x.gate)
 el('result').className='panel result '+(x.gate==='ALLOW'?'good':['FAILED','INTEGRITY_FAILURE','CONFLICTING_EVIDENCE'].includes(x.verdict)?'bad':'warn')
 txt('target',x.target);txt('tested',x.tested)
 const record=x.history.find(h=>h.id===x.runId)
 fields('facts',[['Requirement / suite','FEE-1 · v'+x.version+' · parcel-fee'],['Run ID',x.runId??'No attempt'],['Test results',totals(x.counts)],['Recorded Maven duration',x.duration===null?'Unavailable':x.duration+' ms']])
 fields('proof',[['Integrity',record?.integrity??'No attempt'],['Policy SHA-256',x.policyHash],['Recorded manifest SHA-256',x.digest??'Unavailable'],['Fixture ID',x.fixture]])
 txt('reason',x.findings.map(f=>f.replaceAll('_',' ')).join(' · '))
 txt('next',guidance[x.verdict]??'Check prerequisites and capture again.')
 txt('observed','Live local observation · '+new Date(x.observed).toLocaleString())
 el('historyList').replaceChildren()
 if(!x.history.length)txt('historyList','No captures yet.')
 for(const h of x.history){
  const d=document.createElement('details'),s=document.createElement('summary'),p=document.createElement('p')
  s.textContent='#'+h.sequence+' · '+h.outcome+' · '+h.revision.slice(0,12)
  p.textContent=['Revision '+h.revision,'Run '+h.id,'Recorded · '+totals(h.counts),'Integrity · '+h.integrity,'Current verification · '+h.verification].join('\n')
  d.append(s,p);el('historyList').append(d)
 }
 initialized=true;txt('connection','Live local');txtInit()
 const label=x.history.length===1?'local attempt':'local attempts'
 const outcome=x.receipt?x.receipt+' · Current local gate':'Checked '+x.history.length+' '+label
 message(outcome+' · '+x.verdict+' · '+x.gate)
}
function txtInit(){document.querySelector('[data-op="init"]')!.textContent=initialized?'Reset repository':'Initialize repository'}
async function execute(op:string,resume=''){
 if(active&&!resume)return
 if(op==='import'&&el('verdict').textContent!=='PASS'){message('Import needs a verified passing bundle. Run Passing tests first.','error');return}
 disable(true);clear('Checking…');message('Starting local operation…','busy')
 const key=resume||token(16)
 for(const b of actions)if(b.closest('#scenarios'))b.setAttribute('aria-pressed',String(b.dataset.op===op))
 try{
  if(!resume)await call(op,key)
  latest=key
  for(;;){
   const j=await call('job',key)
   if(j.done){
    if(j.error){clear('Unavailable');message(j.error+' · No decision. Verify again or reset the demo repository.','error')}
    else render(j.data)
    disable(false);return
   }
   message(j.phase+' · '+Math.max(0,Math.floor((Date.now()-j.since)/1000))+' s','busy')
   await wait(650)
  }
 }catch(e){
  if(e instanceof Error&&['409','429'].includes(e.message)){message(e.message==='409'?'Another operation is running. Wait for it to finish.':'Session limit reached. Restart the local server.','error');disable(false)}
  else offline()
 }
}
async function connect(){
 el('retryLive').hidden=true;txt('connection','Connecting')
 try{
  let first=''
  for(;;){
   const r=await call('pair')
   if(r.ready)break
   if(first&&first!==r.id)throw Error()
   first=r.id;txt('code','.\\live-approve.cmd '+r.id);el('pair').hidden=false
   message('Waiting for approval on this computer…');await wait(1500)
  }
  const state=await call('status')
  online=true;txt('code','');el('pair').hidden=true;el('controls').hidden=false;txt('connection','Live local');el('connection').className='tag ready'
  initialized=state.initialized;txtInit();disable(false)
  if(state.busy)await execute('',state.job)
  else if(initialized)await execute('history')
  else message('Ready. Initialize a repository to begin.')
 }catch{offline()}
}
for(const b of actions)b.onclick=()=>execute(b.dataset.op!)
el('retryLive').onclick=connect
setInterval(async()=>{
 if(active||!online||watching)return
 watching=true
 try{
  const s=await call('status')
  if(!active&&s.job&&s.job!==latest)await execute('',s.job)
 }catch{if(!active)offline()}finally{watching=false}
},5000)
connect()
export {}
