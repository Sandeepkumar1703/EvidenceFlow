import {createServer} from 'node:http'
import {readFileSync} from 'node:fs'
import {pathToFileURL} from 'node:url'
const config=JSON.parse(readFileSync('vercel.json','utf8').replace(/^\uFEFF/,''))
const types=new Map([['/index.html','text/html'],['/app.js','text/javascript'],['/style.css','text/css'],['/mark.svg','image/svg+xml']])
export const server=createServer((req,res)=>{
 const path=req.url==='/'?'/index.html':req.url
 if(!types.has(path)){res.writeHead(404);return res.end()}
 for(const {key,value} of config.headers[0].headers)res.setHeader(key,value)
 res.setHeader('Content-Type',types.get(path)+'; charset=utf-8')
 res.end(readFileSync('dist'+path))
})
if(import.meta.url===pathToFileURL(process.argv[1]).href){
 server.once('error',err=>{
   if(err.code!=='EADDRINUSE')throw err
   console.log('Port 4173 is in use. Choosing a free local port.')
   server.listen(0,'127.0.0.1')
 })
 server.on('listening',()=>console.log('EvidenceFlow on http://127.0.0.1:'+server.address().port+'  (Ctrl+C to stop)'))
 server.listen(4173,'127.0.0.1')
}
