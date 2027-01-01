// Old project bookmarks used the site root in both environments.
function routeProjectBookmark(){
  if(['#projects','#reports','#review','#project','#dashboard'].includes(location.hash))
    location.replace('/project'+location.hash)
}
routeProjectBookmark()
window.addEventListener('hashchange',routeProjectBookmark)
const el=id=>document.getElementById(id)
const descriptions={
 pass:'The parcel fee rule charges 500 at exactly 1,000 grams. Four test identities are required.',
 fail:'The fee at 1,000 grams was 800 instead of 500. Check how the verifier handles a failed assertion.',
 stale:'A new commit followed the saved test run. Compare the two revision IDs.',
 missing:'The repository is registered but no attempt has started.',
 skip:'The boundary case was disabled. A successful runner exit alone is insufficient.',
 dirty:'The working tree was edited after testing. A commit ID alone cannot describe that checkout.',
 duplicate:'The build re-imported the same evidence. Check whether the original result still applies.',
 conflict:'Different manifest bytes claimed the same run. The build quarantined the import.',
 corrupt:'The report bytes changed after capture. Results cannot be trusted until integrity is restored.'
}
const pick=el('case'), run=el('run'), proof=el('proof'), status=el('status'), list=el('list')
const clear=()=>{proof.replaceChildren();status.className='';status.textContent='No decision yet';el('context').textContent=descriptions[pick.value]}
pick.onchange=clear
clear()
const add=(parent,tag,text)=>{const item=document.createElement(tag);item.textContent=text;parent.append(item)}
const show=(x,label)=>{
  status.className=x.gate==='ALLOW'?'good':'bad'
  status.textContent=x.verdict+' · '+x.gate
  for(const [name,value] of [['Target revision',x.target],['Tested revision',x.tested]]){
    add(proof,'strong',name)
    add(proof,'code',value??'No recorded revision')
  }
  if(x.replay)add(proof,'p','Build-time replay · '+x.replay)
  if(x.reasons.length)add(proof,'p',x.reasons.join(' · '))
  add(proof,'p',x.action)
  if(x.cases.length){
    add(proof,'strong',x.cases.filter(c=>c.outcome==='passed').length+' of 4 passed · runner exit '+x.runnerExit)
    for(const c of x.cases)add(proof,'code',c.outcome+' · '+c.id)
  }else add(proof,'p','No eligible case results to display.')
  const li=document.createElement('li')
  li.textContent=label+' · '+x.verdict+' · '+x.gate
  add(li,'code',x.target+' · '+x.verifiedAt)
  list.prepend(li)
  if(list.children.length>10)list.lastChild.remove()
}
el('check').onsubmit=async e=>{
  e.preventDefault()
  if(run.disabled)return
  const key=pick.value,label=pick.selectedOptions[0].textContent
  clear()
  run.disabled=pick.disabled=el('reset').disabled=true
  status.textContent='Checking Git and test evidence. This can take up to a minute…'
  try{
    const res=await fetch('/verify/'+key,{method:'POST',headers:{'X-VeriGate':'verify'},signal:AbortSignal.timeout(70000)})
    const data=await res.json()
    if(!res.ok){status.textContent=(data.error||'Unavailable')+' No decision.';return}
    if(data.key!==key||!['ALLOW','BLOCK'].includes(data.gate))throw Error()
    show(data,label)
  }catch{proof.replaceChildren();status.className='bad';status.textContent='No decision. Check your connection and retry.'}
  finally{run.disabled=pick.disabled=el('reset').disabled=false;if(document.activeElement===document.body)run.focus()}
}
el('reset').onclick=()=>{list.replaceChildren();pick.selectedIndex=0;clear();pick.focus()}
