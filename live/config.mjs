import {resolve,dirname,join} from 'node:path'
import {fileURLToPath} from 'node:url'
import fs from 'node:fs'
import {createHash} from 'node:crypto'
export const root=resolve(dirname(fileURLToPath(import.meta.url)),'..')
export const jar=join(root,'private/runtime-45ee5c3/ef.jar')
export const pin='f7038d36ee13fbe806c7cb194b8b26dc62b6aaf647a64d6710ea5c4d52b14fea'
export const revision='45ee5c3c4de283de443a006ea15fda90057f9fd2'
export const sha=b=>createHash('sha256').update(b).digest('hex')
export const hash=f=>sha(fs.readFileSync(f))
export const operations=['init','run','verify','gate','history','import','export','pass','fail','multiple','skip','dirty','stale','corrupt','recover','missing','policy','interrupt','delete','invalid','conflict','changed']
export function check(ok){if(!ok)throw Error('Guard rejected operation')}
export function regular(f){
 const s=fs.lstatSync(f)
 check(!s.isSymbolicLink()&&fs.realpathSync.native(f).toLowerCase()===resolve(f).toLowerCase()&&(s.isDirectory()||s.isFile()&&s.nlink===1))
 return s
}
export function prepare(base){
 regular(join(root,'private'))
 fs.mkdirSync(base,{recursive:true})
 regular(base)
 regular(jar);check(hash(jar)===pin)
 const cache=join(base,'cache/repository')
 if(!fs.existsSync(cache))fs.cpSync(join(root,'private/runtime-45ee5c3/cache/repository'),cache,{recursive:true})
 regular(cache)
 fs.mkdirSync(join(base,'tmp'),{recursive:true})
 regular(join(base,'tmp'))
}
const settingsPath=join(root,'private/runtime-45ee5c3/toolchain.json')
regular(settingsPath)
const settings=JSON.parse(fs.readFileSync(settingsPath,'utf8'))
check(settings.schemaVersion===1)
function trustedPath(value,type){
 check(typeof value==='string'&&value.length>0)
 check(/^[A-Za-z]:[\\/]/.test(value))
 const resolved=fs.realpathSync.native(value)
 const stat=fs.lstatSync(value)
 check(!stat.isSymbolicLink())
 check(resolved.toLowerCase()===resolve(value).toLowerCase())
 check(type==='directory'?stat.isDirectory():stat.isFile())
 return resolved
}
export const java=trustedPath(settings.java,'file')
export const git=trustedPath(settings.git,'file')
export const mavenHome=trustedPath(settings.mavenHome,'directory')
check(java.toLowerCase().endsWith('\\java.exe'))
check(git.toLowerCase().endsWith('\\git.exe'))
regular(join(mavenHome,'lib/maven-core-3.10.3.jar'))
regular(join(mavenHome,'bin/m2.conf'))
export function environment(base){
 const temp=join(base,'tmp')
 return {SystemRoot:'C:\\Windows',WINDIR:'C:\\Windows',ComSpec:'C:\\Windows\\System32\\cmd.exe',
 PATH:[dirname(git),dirname(java),'C:\\Windows\\System32','C:\\Windows'].join(';'),
 TEMP:temp,TMP:temp,HOME:temp,USERPROFILE:temp,APPDATA:temp,LOCALAPPDATA:temp,
 GIT_CONFIG_NOSYSTEM:'1',GIT_CONFIG_GLOBAL:'NUL',GIT_TERMINAL_PROMPT:'0',
 MAVEN_USER_HOME:join(base,'cache'),EF_MAVEN_HOME:mavenHome}
}
