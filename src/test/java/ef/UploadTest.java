package ef;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UploadTest {
    private static final String REPO = "https://github.com/team/project";
    private static final String SHA = "1".repeat(40);
    private static final String XML = "<testsuite tests='1' failures='0' errors='0' skipped='0'>"
            + "<testcase classname='Test' name='works'></testcase></testsuite>";
    private static String b64(byte[] data) { return Base64.getEncoder().encodeToString(data); }

    private Upload.Result check(String xml, String repo, String target, String... copies) throws Exception {
        byte[] bytes = xml.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var artifact = new Reports.Artifact("reports/TEST-A.xml",bytes.length,IO.sha(bytes));
        var manifest = new Upload.Claim(1,REPO,"main",SHA,0,List.of(artifact));
        var files = Arrays.stream(copies).map(s -> new Upload.FilePart("TEST-A.xml",
                b64(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)))).toList();
        return Upload.review(IO.encode(new Upload.Request("project",repo,"main",target,List.of("Test#works"),
                b64(IO.encode(manifest)),files)));
    }

    @Test void consistentIsNeverTrusted() throws Exception {
        var result = check(XML,REPO,SHA,XML);
        assertEquals("CONSISTENT",result.verdict());
        assertEquals("BLOCK",result.gate());
        assertEquals("UNAUTHENTICATED_UPLOAD",result.provenance());
        assertEquals("STALE",check(XML,REPO,"2".repeat(40),XML).verdict());
    }

    @Test void inventoryConflicts() throws Exception {
        assertEquals("INTEGRITY_FAILURE",check(XML,REPO,SHA).verdict());
        assertEquals("INTEGRITY_FAILURE",check(XML,REPO,SHA,XML+" ").verdict());
        assertEquals("INVALID_EVIDENCE",check(XML,REPO,SHA,XML,XML).verdict());
        assertEquals("CONFLICTING_EVIDENCE",check(XML,REPO,SHA,XML,XML+" ").verdict());
        assertEquals("CONFLICTING_EVIDENCE",check(XML,REPO+"2",SHA,XML).verdict());
    }

    @Test void incompleteOrFailed() throws Exception {
        String other = XML.replace("works","other");
        String fail = XML.replace("failures='0'","failures='1'").replace("</testcase>","<failure/></testcase>");
        String skip = XML.replace("skipped='0'","skipped='1'").replace("</testcase>","<skipped/></testcase>");
        assertEquals("INCOMPLETE",check(other,REPO,SHA,other).verdict());
        assertEquals("INCOMPLETE",check(skip,REPO,SHA,skip).verdict());
        assertEquals("FAILED",check(fail,REPO,SHA,fail).verdict());
    }

    @Test void rejectUnsafe() {
        String bad = "<!DOCTYPE x SYSTEM 'file:///invalid'>" + XML;
        assertThrows(IllegalArgumentException.class,()->check(bad,REPO,SHA,bad));
        for (String url : List.of("http://localhost","https://github.com@localhost/a/b",REPO+"/..",REPO+"?x"))
            assertThrows(IllegalArgumentException.class,()->check(XML,url,SHA,XML));
        assertThrows(IllegalArgumentException.class,()->Upload.review(new byte[IO.MIB+1]));
        assertThrows(IllegalArgumentException.class,()->Upload.review("{}".getBytes()));
    }
}
