// Synthetic performance workload only. Never use this as product test evidence.
import {execFileSync} from 'node:child_process';
import {mkdirSync,readFileSync,writeFileSync} from 'node:fs';
import {resolve} from 'node:path';

const name = process.argv[2];
if (!/^bench-[a-z0-9-]+$/.test(name ?? '')) throw Error('Expected fresh bench-NAME');
const cwd = resolve('.evidenceflow',name);
mkdirSync(cwd);
const git = (...args) => execFileSync('git', args, {cwd,stdio:'inherit'});
const write = (file,body) => writeFileSync(resolve(cwd,file),body,{flag:'wx'});
const report = readFileSync('docs/03-build/experiment.md','utf8').replaceAll('\r','');
const pom = report.split('### pom.xml\n\n```xml\n')[1].split('\n```')[0];
write('pom.xml',pom.replace('<artifactId>parcel</artifactId>','<artifactId>synthetic</artifactId>')+'\n');
write('.gitignore','target/\n.evidenceflow/\n');
write('.gitattributes','* text=auto eol=lf\n');
const tests = Array.from({length:100},(_,i)=>'case'+String(i).padStart(3,'0'));
write('ef-suite.json', JSON.stringify({
  suite:{requirementId:'SYNTHETIC-BENCHMARK',requirementVersion:'1',suiteId:'synthetic-100',
    required:tests.map(t=>'sample.VolumeTest#'+t),optional:[],optionalPolicy:'none'},
  command:['mvn','-o','-B','-DfailIfNoTests=true','test']
}, null,2)+'\n');
mkdirSync(resolve(cwd,'src/test/java/sample'),{recursive:true});
write('src/test/java/sample/VolumeTest.java',`package sample;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
// Synthetic, about one MiB of Surefire XML with captured output.
class VolumeTest {
    void sample(int index) {
        assertEquals(index, Integer.parseInt(Integer.toString(index)));
        System.out.println("x".repeat(9900));
    }
${tests.map((t,i)=>'    @Test void '+t+'() { sample('+i+'); }').join('\n')}
}
`);
git('init','-b','main');
git('add','--','.gitignore','.gitattributes','pom.xml','ef-suite.json','src/test/java/sample/VolumeTest.java');
git('diff','--cached','--stat');
git('diff','--cached','--check');
git('check-ignore','-q','.evidenceflow/probe');
git('-c','user.name=OpenAI Codex','-c','user.email=codex@localhost.invalid','commit','-m','test: add isolated synthetic 100-case reference workload');
