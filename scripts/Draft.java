import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.security.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

// Run from a trusted checkout with Java 21. Read evidence only from committed blobs.
class Draft {
    static final int MAX = 10_000_000;
    // Individual assessment notes stay local even if someone pins a historical report.
    static final Pattern ASSESSMENT = Pattern.compile(
        "(?im)^\\h*\\|\\h*(?:card\\h*\\|[^\\r\\n]*?(?:earlier s|owner-confirmed|elapsed|seconds)|"
        + "[abc]\\h*\\|\\h*(?:correct|incorrect|partial)\\h*\\|)|"
        + "^\\h*(?:exact spoken response|pointing observations|elapsed time \\(exact displayed seconds\\))\\h*:");
    static final Pattern SECRET = Pattern.compile(
        "(?i)(?:[a-z]:[\\\\/](?:users|documents and settings)[\\\\/]|/(?:home|Users)/[^/\\s]+/|"
        + "-----BEGIN [^\\r\\n]*PRIVATE KEY|(?:password|passwd|api[-_]?key|secret|token|authorization)[\"']?\\s*[:=]\\s*[\"']?[^\\s\"']|"
        + "bearer\\s+\\S+|gh[pousr]_\\w{12,}|github_pat_|sk-[a-z0-9_-]{12,}|AKIA[A-Z0-9]{16}|"
        + "[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}|https?://[^/\\s]+@|(?:session|thread)[_-]?id\\s*[:=])");
    static void require(boolean ok) throws IOException {
        if (!ok) throw new IOException("Draft validation failed");
    }
    static String sha(byte[] b) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
    }
    static byte[] git(String... args) throws Exception {
        var cmd = new ArrayList<>(List.of("git","--no-replace-objects"));
        cmd.addAll(List.of(args));
        var p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            byte[] data = p.getInputStream().readNBytes(MAX+1);
            require(data.length <= MAX && p.waitFor() == 0);
            return data;
        } finally { p.destroy(); }
    }
    static String text(byte[] bytes) throws IOException {
        return UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }
    static void screen(byte[] bytes) throws IOException {
        String value = text(bytes);
        require(value.indexOf(0)<0 && !SECRET.matcher(value).find() && !ASSESSMENT.matcher(value).find());
    }
    static void allowed(String path) throws IOException {
        require(path.matches("(?:README\\.md|AGENTS\\.md|(?:docs|codex-evidence)/(?:0[1-8]-[a-z-]+/)?[A-Za-z0-9_-]+\\.md)"));
        require(!path.toLowerCase(Locale.ROOT).matches(".*(?:private|answers?|key|evaluator|participant|n6-|transcript|raw|secret|credential|con\\.|nul\\.|prn\\.|aux\\.|(?:com|lpt)[0-9]\\.).*"));
    }
    static void checkSize(long length) throws IOException { require(length>0 && length<=MAX); }
    static Map<String,byte[]> collect(String head) throws Exception {
        var entries = new TreeMap<String,byte[]>();
        var names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        var stages = new HashSet<String>();
        String manifest = text(git("show",head+":scripts/pack.allow"));
        int total=0;
        for(String line: manifest.lines().toList()){
            String[] pair=line.split("  ",-1);
            require(pair.length==2 && pair[0].matches("[0-9a-f]{40,64}"));
            String path=pair[1];
            allowed(path);
            require(names.add(path));
            String meta=text(git("ls-tree",head,"--",path)).stripTrailing();
            require(meta.equals("100644 blob "+pair[0]+"\t"+path));
            byte[] data=git("cat-file","blob",pair[0]);
            total+=data.length;
            checkSize(total);
            try { screen(data); } catch(IOException e){throw new IOException("Review allowlisted document "+path);}
            entries.put(path,data);
            if(path.matches("codex-evidence/0[1-8]-[^/]+/\\d{4}-\\d\\d-\\d\\d-\\d+\\.md"))
                stages.add(path.split("/")[1].substring(0,2));
        }
        require(stages.size()==8);
        String history=text(git("rev-list","--reverse",head));
        require(history.lines().allMatch(x->x.matches("[0-9a-f]{40,64}")));
        entries.put("DRAFT.txt",("LOCAL DRAFT pending owner review. Release withheld.\n"
            +"Sanitized records only. Source links refer to repository revision "+head+
            ".\nCommit history (oldest first)\n"+history).getBytes(UTF_8));
        var sums=new StringBuilder();
        for(var e:entries.entrySet()) sums.append(sha(e.getValue())).append("  ").append(e.getKey()).append('\n');
        entries.put("SHA256SUMS.txt",sums.toString().getBytes(UTF_8));
        for(var data:entries.values()) screen(data);
        return entries;
    }
    static byte[] archive(Map<String,byte[]> entries) throws Exception {
        var buffer=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(buffer)){
            for(var item:entries.entrySet()){
                byte[] data=item.getValue();
                var crc=new CRC32();
                crc.update(data);
                var entry=new ZipEntry(item.getKey());
                entry.setMethod(ZipEntry.STORED);
                entry.setSize(data.length);
                entry.setCrc(crc.getValue());
                entry.setTimeLocal(LocalDateTime.of(2000,1,1,0,0));
                zip.putNextEntry(entry);
                zip.write(data);
                zip.closeEntry();
            }
        }
        checkSize(buffer.size());
        return buffer.toByteArray();
    }
    static void validate(Path file,Map<String,byte[]> expected,String digest) throws Exception {
        require(Files.isRegularFile(file,NOFOLLOW_LINKS));
        checkSize(Files.size(file));
        require(sha(Files.readAllBytes(file)).equals(digest));
        try(var zip=new ZipFile(file.toFile())){
            var remaining=new HashSet<>(expected.keySet());
            for(var it=zip.entries();it.hasMoreElements();){
                var entry=it.nextElement();
                require(remaining.remove(entry.getName()));
                byte[] data=expected.get(entry.getName());
                require(entry.getSize()==data.length);
                try(var stream=zip.getInputStream(entry)){
                    byte[] actual=stream.readNBytes(data.length+1);
                    require(Arrays.equals(actual,data));
                    screen(actual);
                }
            }
            require(remaining.isEmpty());
        }
    }
    interface Check { void run() throws Exception; }
    static void rejects(Check check) throws Exception {
        try {check.run();} catch(IOException expected){return;}
        throw new AssertionError("Expected rejection");
    }
    static void tests() throws Exception {
        for(String s:List.of("password=test","api_key: 'test'","-----BEGIN PRIVATE KEY-----",
                "token=x","a@example.org","C:\\Users\\fixture","/home/person/file"))
            rejects(()->screen(s.getBytes(UTF_8)));
        for(String s:List.of("| Card | Target | Earlier s |", "| B | Correct | Partial |",
                "Exact spoken response: test", "Pointing observations: test"))
            rejects(()->screen(s.getBytes(UTF_8)));
        screen("N6/T19 unresolved. Aggregate score 11/12.".getBytes(UTF_8));
        rejects(()->screen(new byte[]{(byte)255}));
        for(String p:List.of("../a","docs/../x.md","docs/01-plan/private.md","docs/evaluator.md",
                "docs/key.md","docs/CON.md","target/secret.txt",".evidenceflow/wp3/evaluator/key.txt","C:/x.md"))
            rejects(()->allowed(p));
        var one=Map.of("README.md","safe".getBytes(UTF_8));
        var bytes=archive(one);
        require(Arrays.equals(bytes,archive(one)));
        int overhead=bytes.length-4;
        for(int size:List.of(MAX-1,MAX))
            require(archive(Map.of("README.md",new byte[size-overhead])).length==size);
        rejects(()->archive(Map.of("README.md",new byte[MAX+1-overhead])));
        Path file=Files.createTempFile("draft-test-", ".zip");
        try {
            Files.write(file,bytes);
            validate(file,one,sha(bytes));
            rejects(()->validate(file,Map.of("README.md","evil".getBytes(UTF_8)),sha(bytes)));
            bytes[39]^=1;
            Files.write(file,bytes);
            rejects(()->validate(file,one,sha(bytes)));
        } finally { Files.delete(file); }
        System.out.println("Draft controls passed");
    }
    public static void main(String[] args) throws Exception {
        if(args.length==1 && args[0].equals("test")){ tests(); return; }
        require(args.length==1 && args[0].matches("target/[A-Za-z0-9_-]+"));
        Path dir=Path.of(args[0]), parent=dir.getParent();
        require(Files.isDirectory(parent,NOFOLLOW_LINKS) && parent.toRealPath().equals(parent.toRealPath(NOFOLLOW_LINKS)));
        require(Files.notExists(dir,NOFOLLOW_LINKS));
        String head=text(git("rev-parse","HEAD")).strip();
        var entries=collect(head);
        byte[] bytes=archive(entries);
        String digest=sha(bytes);
        require(head.equals(text(git("rev-parse","HEAD")).strip()));
        Files.createDirectory(dir);
        Path tmp=dir.resolve("pending.tmp"), dest=dir.resolve("EvidenceFlow-DRAFT.zip");
        Files.write(tmp,bytes,StandardOpenOption.CREATE_NEW);
        validate(tmp,entries,digest);
        Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE);
        Path side=dir.resolve("EvidenceFlow-DRAFT.zip.sha256");
        String sum=digest+"  "+dest.getFileName()+"\n";
        Files.writeString(side,sum,StandardOpenOption.CREATE_NEW);
        require(Files.readString(side).equals(sum));
        validate(dest,entries,digest);
        System.out.println("DRAFT "+head+" entries="+entries.size()+" bytes="+bytes.length+" SHA256="+digest);
    }
}
