package verigate;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static verigate.IO.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

final class Store implements AutoCloseable {
    record Registration(UUID id, String binding, String approvedBuild) {}
    record Start(UUID repositoryId, UUID evidenceId, int sequence, String requirementId,
                 String suiteId, String commit, String policySha256, String time) {}
    record End(UUID evidenceId, String startSha256, String manifestSha256, String diagnostic) {}
    record Attempt(Path dir, Start start) {
        void finish(String digest, String diagnostic) throws IOException {
            var end = new End(start.evidenceId, sha(read(dir.resolve("start.json"), MIB)), digest, diagnostic);
            publish(dir.resolve("end.json"), encode(end));
        }

        End end() throws IOException {
            Path file = dir.resolve("end.json");
            if (Files.notExists(file, NOFOLLOW_LINKS)) return null;
            return decode(read(file, MIB), End.class);
        }
    }

    final Path home;
    final Registration registration;
    private final FileChannel channel;
    private final List<Attempt> attempts = new ArrayList<>();
    private final List<Imports.Claim> claims = new ArrayList<>();

    List<Attempt> newestFirst() { return Collections.unmodifiableList(attempts.reversed()); }
    List<Imports.Claim> claims() { return Collections.unmodifiableList(claims); }

    void conflicts(Attempt a, Decision d) {
        if (claims.stream().anyMatch(c -> c.conflicts().contains(a.start.evidenceId)))
            d.add(CONFLICTING_EVIDENCE, "CONTRADICTORY_IMPORT");
    }

    Store(Path home, String binding, String build, boolean init) throws IOException {
        if (init && Files.notExists(home, NOFOLLOW_LINKS)) Files.createDirectory(home);
        this.home = safe(home);
        Path lock = home.resolve("lock");
        if (Files.exists(lock, NOFOLLOW_LINKS)) safe(lock);
        channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE, NOFOLLOW_LINKS);
        try {
            if (channel.tryLock() == null) throw new IOException("Busy");
            Path file = home.resolve("registration.json");
            if (init && Files.notExists(file, NOFOLLOW_LINKS)) {
                Files.createDirectory(home.resolve("attempts"));
                publish(file, encode(new Registration(UUID.randomUUID(), binding, build)));
            }
            registration = decode(read(file, MIB), Registration.class);
            require(registration.binding.equals(binding) && registration.id.version() == 4);
            if (init) require(registration.approvedBuild.equals(build));
        } catch (Exception e) {
            channel.close();
            throw e;
        }
    }

    public void close() throws IOException { channel.close(); }

    void load(Decision d) throws IOException {
        Set<UUID> ids = new HashSet<>();
        try (var paths = Files.list(safe(home.resolve("attempts")))) {
            for (var dir : paths.limit(10001).sorted().toList()) {
                require(attempts.size() < 10000);
                var bytes = read(safe(dir).resolve("start.json"), MIB);
                var start = decode(bytes, Start.class);
                // Validate routing data before filtering by revision. Otherwise changing
                // the newest failed attempt's commit could resurrect an older pass.
                var attempt = new Attempt(dir, start);
                var end = attempt.end();
                if (end != null) {
                    if (!start.evidenceId.equals(end.evidenceId))
                        d.add(CONFLICTING_EVIDENCE, "END_ID");
                    if (!sha(bytes).equals(end.startSha256))
                        d.add(INTEGRITY_FAILURE, "START_CHANGED");
                }
                require(registration.id.equals(start.repositoryId) && start.evidenceId.version() == 4
                        && start.commit.matches("[0-9a-f]{40}([0-9a-f]{24})?")
                        && start.policySha256.matches("[0-9a-f]{64}")
                        && start.requirementId.matches(Policy.ID) && start.suiteId.matches(Policy.ID));
                Instant.parse(start.time);
                if (!ids.add(start.evidenceId) || start.sequence != attempts.size() + 1
                        || !dir.getFileName().toString().equals(number(start.sequence))) {
                    d.add(CONFLICTING_EVIDENCE, "AMBIGUOUS_ORDER_OR_ID");
                }
                attempts.add(attempt);
            }
        }
        claims.addAll(Imports.list(home));
    }

    private static String number(int seq) { return String.format(Locale.ROOT, "%08d", seq); }

    Attempt begin(Policy.Inputs p, String head) throws IOException {
        int seq = attempts.size() + 1;
        require(seq <= 10000);
        var start = new Start(registration.id, UUID.randomUUID(), seq, p.suite().requirementId(),
                p.suite().suiteId(), head, p.policySha256(), Instant.now().toString());
        Path dir = Files.createDirectory(home.resolve("attempts").resolve(number(seq)));
        publish(dir.resolve("start.json"), encode(start));
        var a = new Attempt(dir, start);
        attempts.add(a);
        return a;
    }

    Attempt select(Policy p, String target, Decision d) {
        Attempt historical = null;
        for (var a : attempts.reversed()) {
            if (!a.start.suiteId.equals(p.suiteId()) || !a.start.requirementId.equals(p.requirementId())) continue;
            if (target.equals(a.start.commit)) return a;
            if (historical == null) historical = a;
        }
        if (historical == null) d.add(MISSING, "NO_LOCAL_ATTEMPT");
        else d.add(STALE, "OTHER_REVISION");
        return historical;
    }

    // Compare exact content only after independent schema and inventory checks.
    static boolean identicalReplay(End end, byte[] incoming, Decision d) {
        if (end.manifestSha256.equals(sha(incoming))) return true;
        d.add(CONFLICTING_EVIDENCE, "ID_REUSED");
        return false;
    }
}
