package ef;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

import static ef.IO.*;

final class Reports {
    record Artifact(String path, int bytes, String sha256) {}
    record Inventory(List<Artifact> artifacts, List<byte[]> bytes) {}

    static void validatePath(String path) {
        require(path.length() <= 256 && path.matches("reports/TEST-[A-Za-z0-9_$.-]+\\.xml"));
    }

    static Inventory load(Path dir, boolean runner) throws IOException {
        List<Artifact> artifacts = new ArrayList<>();
        List<byte[]> content = new ArrayList<>();
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        int total = 0;
        if (runner && Files.notExists(dir, LinkOption.NOFOLLOW_LINKS)) return new Inventory(artifacts, content);
        try (var entries = Files.list(safe(dir))) {
            for (Path path : entries.limit(257).sorted(Comparator.comparing(p -> p.getFileName().toString())).toList()) {
                String name = path.getFileName().toString();
                require(names.size() < 256 && names.add(name));
                safe(path);
                if (runner && !name.toLowerCase(Locale.ROOT).endsWith(".xml")) continue;
                validatePath("reports/" + name);
                byte[] bytes = read(path, 2 * MIB);
                total += bytes.length;
                require(bytes.length > 0 && total <= 8 * MIB && artifacts.size() < 64);
                artifacts.add(new Artifact("reports/" + name, bytes.length, sha(bytes)));
                content.add(bytes);
            }
        }
        return new Inventory(artifacts, content);
    }

    static Results parse(List<byte[]> files) throws IOException {
        return parse(files, (publicId, systemId) -> { throw new SAXException("No external resources"); });
    }

    static Results parse(List<byte[]> files, EntityResolver resolver) throws IOException {
        var outcomes = new TreeMap<String,String>();
        var kinds = new HashMap<String,Boolean>();
        for (byte[] bytes : files) {
            require(bytes.length <= 2 * MIB);
            XMLReader reader;
            try {
                var factory = SAXParserFactory.newDefaultInstance();
                factory.setXIncludeAware(false);
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
                factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
                factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
                reader = factory.newSAXParser().getXMLReader();
                reader.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                reader.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            } catch (Exception e) {
                throw new IOException("Secure XML controls unavailable", e);
            }
            var handler = new Suite(outcomes, kinds);
            reader.setContentHandler(handler);
            reader.setErrorHandler(handler);
            reader.setEntityResolver(resolver);
            try {
                reader.parse(new InputSource(new ByteArrayInputStream(bytes)));
            } catch (SAXException | IOException e) {
                throw new IllegalArgumentException("Invalid Surefire XML", e);
            }
        }
        return new Results(outcomes.keySet().stream().filter(k -> !outcomes.get(k).equals("skipped")).toList(),
                cases(outcomes,"pass"), cases(outcomes,"failure"), cases(outcomes,"error"), cases(outcomes,"skipped"));
    }

    private static List<String> cases(Map<String,String> outcomes, String kind) {
        return outcomes.keySet().stream().filter(k -> outcomes.get(k).equals(kind)).toList();
    }

    private static final class Suite extends DefaultHandler {
        private final Map<String,String> outcomes;
        private final Deque<String> parents = new ArrayDeque<>();
        private int elements;
        private int tests, failures, errors, skipped;
        private String id, outcome;
        private final Map<String,Boolean> kinds;
        Suite(Map<String,String> outcomes, Map<String,Boolean> kinds) {
            this.outcomes = outcomes;
            this.kinds = kinds;
        }

        private int count(Attributes a, String key) {
            String n = a.getValue(key);
            require(n != null && n.matches("[0-9]{1,5}"));
            return Integer.parseInt(n);
        }

        @Override public void startElement(String uri, String local, String tag, Attributes a) {
            require(parents.size() < 32 && a.getLength() <= 64 && ++elements <= 50000);
            String parent = parents.peek();
            if (parent == null) {
                require(tag.equals("testsuite"));
                tests = count(a,"tests");
                failures = count(a,"failures");
                errors = count(a,"errors");
                skipped = count(a,"skipped");
            } else if (parent.equals("testsuite") && tag.equals("testcase")) {
                String cls = a.getValue("classname"), method = a.getValue("name");
                require(cls != null && method != null);
                // Only a plain zero-argument method may use the legacy () alias.
                if (method.endsWith("()")) {
                    method = method.substring(0, method.length() - 2);
                    require(method.indexOf('(') < 0);
                }
                id = cls + "#" + method;
                Policy.validateCase(id, kinds);
                outcome = "pass";
            } else if (parent.equals("testcase") && Set.of("failure","error","skipped").contains(tag)) {
                require(outcome.equals("pass"));
                outcome = tag;
            } else {
                require(parent.equals("testsuite") && tag.equals("properties")
                        || parent.equals("properties") && tag.equals("property")
                        || Set.of("testsuite","testcase").contains(parent)
                            && Set.of("system-out","system-err").contains(tag));
            }
            parents.push(tag);
        }

        @Override public void endElement(String uri, String local, String tag) {
            parents.pop();
            if (tag.equals("testcase")) {
                require(outcomes.size() < 10000 && outcomes.putIfAbsent(id, outcome) == null);
                tests--;
                switch (outcome) {
                    case "failure" -> failures--;
                    case "error" -> errors--;
                    case "skipped" -> skipped--;
                }
            } else if (tag.equals("testsuite")) {
                require(tests == 0 && failures == 0 && errors == 0 && skipped == 0);
            }
        }
    }
}
