const el=id=>document.getElementById(id)
const value=id=>el(id).value.trim()
const form=el('review'), history=[]
let download,lookup
function resetReport(){
  if(download)URL.revokeObjectURL(download)
  el('save').hidden=true
  el('save').removeAttribute('href')
  el('result').textContent='No report selected.'
}
function display(report){
  resetReport()
  const title=document.createElement('strong')
  title.textContent=report.verdict+' · '+report.gate
  el('result').replaceChildren(title)
  for(const text of [report.project+' · '+report.branch,report.repository,'Target '+report.target,
    'Claimed '+report.tested,'Unauthenticated upload · '+report.reviewedAt,
    ...Object.values(report.findings).flat(),report.action]){
    const p=document.createElement('p')
    p.textContent=text
    el('result').append(p)
  }
  download=URL.createObjectURL(new Blob([JSON.stringify(report,null,2)],{type:'application/json'}))
  el('save').href=download
  el('save').hidden=false
  el('heading').focus()
}
function list(){
  el('names').textContent=[...new Set(history.map(x=>x.project+' · '+x.repository))].join(' / ')||'No projects reviewed in this tab.'
  el('reviews').replaceChildren(...history.map(report=>{
    const button=document.createElement('button')
    button.textContent=report.project+' · '+report.target.slice(0,8)+' · '+report.verdict+' · '+report.reviewedAt
    button.onclick=()=>display(report)
    return button
  }))
}
function revision(){
  const repository=value('repo'),branch=value('branch'),target=value('target')
  if(!/^https:\/\/github\.com\/[A-Za-z0-9][A-Za-z0-9-]{0,38}\/[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}$/.test(repository)||repository.endsWith('.git'))
    throw Error('Use https://github.com/owner/repository without .git or a trailing slash.')
  if(!/^[A-Za-z0-9_][A-Za-z0-9._/-]{0,127}$/.test(branch)||branch.includes('..')||branch.split('/').some(s=>!s||s.startsWith('.')||s.endsWith('.')||s.endsWith('.lock')))
    throw Error('Enter a branch name such as main or feature/cart.')
  if(!/^[a-f0-9]{40}$/.test(target))throw Error('Enter a full lowercase commit SHA.')
  return {repository,branch,target}
}
el('lookup').onclick=async()=>{
  lookup?.abort()
  const current=lookup=new AbortController()
  const status=el('github')
  try{
    const {repository,branch,target}=revision()
    status.textContent='Checking public branch…'
    const path=new URL(repository).pathname
    const response=await fetch('https://api.github.com/repos'+path+'/branches/'+encodeURIComponent(branch),
      {credentials:'omit',redirect:'error',cache:'no-store',signal:AbortSignal.any([current.signal,AbortSignal.timeout(9000)])})
    if(!response.ok)throw Error('GitHub lookup unavailable. Check the public branch or retry later. HTTP '+response.status)
    const data=await response.json()
    if(data.name!==branch||!/^[a-f0-9]{40}$/.test(data.commit?.sha))throw Error('Unexpected GitHub response.')
    if(!current.signal.aborted)status.textContent=(data.commit.sha===target?'Matches':'Differs from')+' current branch tip '+data.commit.sha+'. This does not prove test execution.'
  }catch(e){if(!current.signal.aborted)status.textContent=e.message}
}
async function base64(file){
  const bytes=new Uint8Array(await file.arrayBuffer())
  let text=''
  for(let i=0;i<bytes.length;i+=8192)text+=String.fromCharCode(...bytes.subarray(i,i+8192))
  return btoa(text)
}
form.oninput=()=>{
  lookup?.abort()
  el('github').textContent='Optional lookup sends repository and branch to GitHub.'
  el('notice').textContent=''
  resetReport()
}
form.onsubmit=async event=>{
  event.preventDefault()
  const notice=el('notice')
  resetReport()
  notice.textContent='Checking evidence…'
  const controls=[...form.elements,el('clear')]
  controls.forEach(c=>c.disabled=true)
  try{
    const fields=revision(),project=value('project')
    if(!/^[A-Za-z0-9][A-Za-z0-9 ._-]{0,79}$/.test(project))throw Error('Use letters, digits, spaces, dots, hyphens or underscores for the project name.')
    const required=value('required').split(/\r?\n/).map(x=>x.trim()).filter(Boolean)
    if(!required.length||required.length>100||new Set(required).size!==required.length||required.some(x=>!x.includes('#')||x.length>256))
      throw Error('List 1–100 distinct Class#method identities, one per line.')
    const manifest=el('manifest').files[0],reports=[...el('xml').files]
    if(!manifest?.size||manifest.size>16384)throw Error('Select a nonempty manifest up to 16 KiB.')
    if(!reports.length||reports.length>16||reports.some(f=>!f.size||f.size>262144||!/^TEST-[A-Za-z0-9_$.-]+\.xml$/.test(f.name))||
      reports.reduce((sum,f)=>sum+f.size,0)>524288)throw Error('Select 1–16 TEST-*.xml reports within the size limits.')
    const files=await Promise.all(reports.map(async f=>({name:f.name,base64:await base64(f)})))
    const response=await fetch('/api/review',{method:'POST',credentials:'omit',redirect:'error',
      headers:{'Content-Type':'application/json','X-EvidenceFlow':'verify'},signal:AbortSignal.timeout(72000),
      body:JSON.stringify({...fields,project,required,manifest:await base64(manifest),files})})
    const report=await response.json()
    if(!response.ok)throw Error(report.error||'Request rejected.')
    if(report.gate!=='BLOCK'||report.target!==fields.target||report.provenance!=='UNAUTHENTICATED_UPLOAD')throw Error('Unexpected response.')
    display(report)
    history.unshift(report)
    history.splice(10)
    list()
    notice.textContent='Review complete. '+report.verdict+'. Gate blocked.'
  }catch(e){notice.textContent='No decision. '+e.message}
  finally{controls.forEach(c=>c.disabled=false)}
}
function clearSession(){
  form.reset()
  form.oninput()
  history.length=0
  list()
}
el('clear').onclick=clearSession
window.addEventListener('pagehide',clearSession)
