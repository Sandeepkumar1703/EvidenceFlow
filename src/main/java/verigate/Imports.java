package verigate;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static verigate.IO.*;
import static verigate.Decision.Verdict.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Inbound documents never allocate a local sequence or replace a local run. */
final class Imports {
    record Claim(UUID evidenceId, String commit, int sequence, String receivedAt,
                 String manifestSha256, List<UUID> conflicts) {}

    static List<Claim> list(Path home) throws IOException {
        Path q = home.resolve("quarantine");
        if (Files.notExists(q, NOFOLLOW_LINKS)) return List.of();
        var claims = new ArrayList<Claim>();
        try (var entries = Files.list(safe(q))) {
            for (var path : entries.limit(1001).sorted().toList()) {
                require(claims.size() < 1000);
                Path dir = safe(path);
                require(Files.isDirectory(dir, NOFOLLOW_LINKS));
                byte[] record = read(safe(dir.resolve("claim.json")), MIB);
                var claim = decode(record, Claim.class);
                require(dir.getFileName().toString().equals(sha(record))
                        && claim.manifestSha256.matches("[0-9a-f]{64}")
                        && claim.commit.matches("[0-9a-f]{40}([0-9a-f]{24})?"));
                Instant.parse(claim.receivedAt);
                byte[] manifestBytes = read(safe(dir.resolve("manifest.json")), MIB);
                require(sha(manifestBytes).equals(claim.manifestSha256));
                Manifest manifest = Manifest.imported(manifestBytes);
                require(manifest.evidenceId().equals(claim.evidenceId())
                        && manifest.commit().equals(claim.commit())
                        && manifest.sequence() == claim.sequence());
                var inventory = Reports.load(safe(dir.resolve("reports")), false);
                require(!manifest.artifacts().isEmpty()
                        && manifest.artifacts().equals(inventory.artifacts())
                        && manifest.results().equals(Reports.parse(inventory.bytes())));
                try (var content = Files.list(dir)) {
                    var names = content.map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.toSet());
                    require(names.equals(Set.of("claim.json", "manifest.json", "reports")));
                }
                claims.add(claim);
            }
        }
        claims.sort(Comparator.comparing((Claim c) -> Instant.parse(c.receivedAt())).reversed()
                .thenComparing(Claim::manifestSha256));
        return claims;
    }

    private static Path manifestFile(Path dir) throws IOException {
        // Local attempt directories may include private sidecars. Do not read or copy those.
        Path result = null;
        var sidecars = Set.of("start.json","end.json","process.json","command.json",
                "stdout.log","stderr.log","cleanup.json","claim.json","reports");
        try (var entries = Files.list(dir)) {
            int count = 0;
            for (Path entry : entries.limit(12).toList()) {
                require(++count <= 10);
                String name = safe(entry).getFileName().toString();
                if (sidecars.contains(name)) continue;
                require(result == null && name.matches("[A-Za-z0-9_.-]{1,100}\\.json"));
                result = entry;
            }
        }
        require(result != null);
        return result;
    }

    static String accept(Store store, Path source, Git git, Policy.Inputs inputs,
                         Decision d, Map<String,Object> output) throws IOException, InterruptedException {
        if (!d.findings().isEmpty()) return "REJECTED";
        Path dir = localDirectory(source);
        byte[] bytes = read(manifestFile(dir), MIB);
        var m = Manifest.imported(bytes);
        require(m.repositoryId().equals(store.registration.id()));
        require(m.suite().requirementId().equals(inputs.suite().requirementId())
                && m.suite().suiteId().equals(inputs.suite().suiteId()));
        require(m.before().stable(m.commit()) && m.after().stable(m.commit()));
        require(!Instant.parse(m.execution().endedAt()).isAfter(Instant.now()));
        require(!m.artifacts().isEmpty());
        var inventory = Reports.load(dir.resolve("reports"), false);
        if (!inventory.artifacts().equals(m.artifacts())) {
            d.add(INTEGRITY_FAILURE,"INVENTORY_OR_HASH_CHANGED");
            return "REJECTED";
        }
        require(m.results().equals(Reports.parse(inventory.bytes())));
        output.put("runId", m.evidenceId());
        output.put("tested", m.commit());
        output.put("source", "IMPORTED_CLAIM");
        String digest = sha(bytes);
        var conflicts = new TreeSet<UUID>();
        for (var a : store.newestFirst()) {
            var start = a.start();
            boolean sameId = start.evidenceId().equals(m.evidenceId());
            if (sameId && a.end() != null && a.end().manifestSha256().equals(digest)) {
                m.match(start);
                // A replay cannot repair missing or corrupt local files.
                var local = new Engine();
                local.inspect(a, inputs, null);
                store.conflicts(a, local.decision);
                if (local.decision.findings().keySet().stream().anyMatch(v -> v.ordinal() < DIRTY_WORKTREE.ordinal())) {
                    d.add(local.decision.primary(),"LOCAL_RECORD_BLOCKED");
                    return "REJECTED";
                }
                output.put("source","IDENTICAL_LOCAL_REPLAY");
                return "UNCHANGED";
            }
            if (sameId || start.sequence() == m.sequence()) conflicts.add(start.evidenceId());
        }
        // Only a full hex commit name reaches Git. No ref expressions, fetch or checkout.
        try {
            require(git.git("rev-parse","--verify",m.commit()+"^{commit}").equals(m.commit()));
        } catch (IOException unknownRevision) {
            d.add(INVALID_EVIDENCE, "UNKNOWN_REVISION");
            return "REJECTED";
        }
        boolean priorConflict = false;
        for (var claim : store.claims()) {
            if (claim.manifestSha256.equals(digest)) {
                d.add(claim.conflicts.isEmpty() ? INVALID_EVIDENCE : CONFLICTING_EVIDENCE, "ALREADY_QUARANTINED");
                return "QUARANTINED";
            }
            if (claim.evidenceId.equals(m.evidenceId()) || claim.sequence == m.sequence()) priorConflict = true;
        }
        require(store.claims().size() < 1000);
        var record = new Claim(m.evidenceId(), m.commit(), m.sequence(), Instant.now().toString(),
                digest, List.copyOf(conflicts));
        Path q = directory(store.home.resolve("quarantine"));
        Path tmp = Files.createTempDirectory(store.home, ".incoming-");
        publish(tmp.resolve("manifest.json"), bytes);
        var reports = Files.createDirectory(tmp.resolve("reports"));
        for (int i = 0; i < m.artifacts().size(); i++) {
            var file = Path.of(m.artifacts().get(i).path()).getFileName();
            publish(reports.resolve(file), inventory.bytes().get(i));
        }
        byte[] encoded = encode(record);
        publish(tmp.resolve("claim.json"), encoded);
        // All reads and writes precede the commit point. A crash leaves an ignored staging directory.
        Files.move(tmp, q.resolve(sha(encoded)), StandardCopyOption.ATOMIC_MOVE);
        if (!conflicts.isEmpty() || priorConflict) d.add(CONFLICTING_EVIDENCE, "IDENTITY_COLLISION");
        else d.add(INVALID_EVIDENCE,"NO_LOCAL_CAPTURE");
        if (!m.suite().equals(inputs.suite()) || !m.configuration().policySha256().equals(inputs.policySha256())
                || !m.configuration().buildSha256().equals(inputs.buildSha256())) d.add(STALE, "INPUTS_CHANGED");
        return "QUARANTINED";
    }
}
