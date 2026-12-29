import fs from 'node:fs'
import {join} from 'node:path'
import {root} from './config.mjs'
const base=join(root,'private/live')
if(!fs.existsSync(join(base,'server.lock')))throw Error('No active live server')
const command=process.argv[2]
if(command==='stop'){
 fs.writeFileSync(join(base,'stop'),'')
 console.log('Shutdown requested. Active work will finish first.')
}else{
 if(!/^[a-f0-9]{12}$/.test(command))throw Error('Enter the 12 lowercase characters shown on this computer.')
 fs.writeFileSync(join(base,'approve-'+command),'',{flag:'wx'})
 console.log('Approval recorded for this code only.')
}
