const paths:Record<string,string>={
 book:'M12 6Q7 3 2 5v15q5-2 10 1 5-3 10-1V5q-5-2-10 1v15',
 arrow:'M3 12h17m-7-7 7 7-7 7',down:'M6 9l6 6 6-6',
 cube:'M12 2 3 7v10l9 5 9-5V7zM3 7l9 5 9-5m-9 5v10',
 check:'M9 12l2 2 5-5M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 cross:'M9 9l6 6m0-6-6 6M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 clock:'M12 6v6l4 2M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 half:'M12 2a10 10 0 1 0 10 10M12 2v10h10M17 3l1 1m3 3v1',
 warn:'M12 3 1 21h22zM12 10v4m0 3v.4',
 shield:'M12 2 3 6q0 12 9 16 9-4 9-16zM12 8v4m0 3v.5',
 missing:'M8 12h8M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 off:'M5 5l14 14M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0',
 git:'M2 12h5m10 0h5M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0',
 match:'M5 9h14M5 15h14',diff:'M5 9h14M5 15h14M16 4 8 20'
}
function icon(name:string,size=18){return `<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[name]}"/></svg>`}
const el=(id:string)=>document.getElementById(id)!
document.querySelectorAll<HTMLElement>('[data-icon]').forEach(i=>i.innerHTML=icon(i.dataset.icon!))
const A='7c6e434',B='09cabb0',C='65473c7',D='eb32437'
const pass='4 passed · 0 skipped'
const cases=[
 ['PASS','good','check',A,A,'E1 · 01',pass,'Verified','All four required tests passed on the exact target commit with a clean worktree.','Send this run for human review. Only the test gate is open.'],
 ['FAILED','bad','cross',C,C,'E4 · 03','3 passed · 1 failed','Verified','At 1,000 g the boundary test expected 500 and received 800. A newer failure cannot be ignored.','Correct the fee threshold, commit the fix and run the full suite.'],
 ['STALE','warn','clock',B,A,'E1 · 01',pass,'Prior run only','The tests passed on 7c6e434. The target changed to 09cabb0 before its first run.','Capture fresh evidence on the new commit.'],
 ['INCOMPLETE','warn','half',D,D,'Demo · 05','3 passed · 1 skipped','Intact','A retry skipped a required case. It supersedes the earlier pass on this commit.','Remove the skip and rerun all four cases.'],
 ['DIRTY_WORKTREE','warn','warn',D,D,'Demo · 06',pass,'Intact','Uncommitted edits make the checkout different from the tested commit.','Commit or set aside edits, then verify the clean target and rerun if needed.'],
 ['INTEGRITY_FAILURE','bad','shield',D,D,'Demo · 07','Untrusted','Digest mismatch','A stored XML report changed after capture. Its outcomes cannot be trusted.','Preserve the discrepancy, investigate and make a new trusted capture.'],
 ['MISSING','other','missing',D,'None','None','No attempt','No evidence','This example starts with an empty local history for the declared suite.','Run the declared suite on the clean target.'],
 ['UNAVAILABLE','other','off','Unknown','Unknown','Unknown','Unknown','Not checked','Git could not resolve HEAD. There is no reliable revision to evaluate.','Restore Git access and verify the checkout again.'],
 ...[B,D].map((sha,i)=>['PASS','good','check',sha,sha,i?'E5 · 04':'E3 · 02',pass,'Verified',i?'The corrected threshold passed all four tests on a new commit.':'Fresh evidence on the new commit replaced the stale comparison.','Request human review for this exact run.'])
]
// Static allowlist only. No location, storage or visitor input enters HTML.
const choices=el('choices')
choices.innerHTML=cases.slice(0,8).map(([v,t,i])=>`<button aria-label="${v}" class="${t}" aria-controls="result">${icon(i)}${v}</button>`).join('')
function select(n:number){
 const [v,t,i,target,tested,run,counts,integrity,why,next]=cases[n]
 const historical=n<3||n>=8
 Array.from(choices.children).forEach((b,k)=>b.setAttribute('aria-pressed',String(k===(n>=8?0:n))))
 const commit=(label:string,sha:string)=>`<div class="commit">${icon('git',23)}<div><small>${label} revision</small><code>${sha}</code></div></div>`
 const fields=[['Requirement','FEE-1 · v1'],['Test suite','parcel-fee'],['Run alias',run],['Policy · SHA-256',n===7?'Unknown':'1aa60690…cbdcb0f2'],['Test results',counts],['Evidence integrity',integrity]]
 el('result').className='panel result '+t
 el('result').innerHTML=`<div class="status"><strong class="row">${icon(i,27)}${v}</strong><span class="gate">Test gate · ${v==='PASS'?'ALLOW':'BLOCK'}</span></div>
 <div class="body"><div class="commits">${commit('Target',target)}${icon(n===2?'diff':n===6||n===7?'missing':'match',22)}${commit('Tested',tested)}</div>
 <dl>${fields.map(([k,value])=>`<div><dt>${k}</dt><dd>${value}</dd></div>`).join('')}</dl>
 <p>${why}</p><p><strong>Next step</strong> · ${next}</p>
 <small>${historical?'Historical replay · Stage 04 parcel fixture':'Simulated scenario · Independent example'} · Abbreviated IDs</small></div>`
}
Array.from(choices.children).forEach((b,k)=>b.addEventListener('click',()=>select(k)))
select(0)
const timeline=[0,2,8,1,9]
const notes=['Baseline · All four passed · Integrity verified','Before capture · Only 7c6e434 had evidence','Fresh run · All four passed · Integrity verified','Boundary regression · One failure · Integrity verified','Correction · All four passed · Integrity verified']
el('timeline').innerHTML=timeline.map((n,k)=>`<a class="event ${cases[n][1]}" href="#demo">${icon('git',22)}<span>${cases[n][3]}</span><b>${cases[n][0]}</b><span>${notes[k]}</span></a>`).join('')
Array.from(el('timeline').children).forEach((a,k)=>a.addEventListener('click',()=>select(timeline[k])))
el('retry').onclick=()=>select(3)
el('steps').innerHTML=[['Git revision','Resolve clean HEAD.'],['Evidence capture','Record scope and start order.'],['Test execution','Run JUnit with Maven.'],['Evidence storage','Seal reports and hashes locally.'],['Verification','Compare revision, policy and cases.'],['Gate decision','Allow only a pass.'],['Human review','Review the exact run separately.']].map(([title,body],i)=>`<li><span>0${i+1}</span><strong>${title}</strong>${body}</li>`).join('')
