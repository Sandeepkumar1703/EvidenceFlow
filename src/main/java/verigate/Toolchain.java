package verigate;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import static verigate.IO.*;
import static java.nio.charset.StandardCharsets.UTF_8;

record Toolchain(Path java, Path home, Path launcher, Path repo, String javaVersion,
                 String mavenVersion, String digest) {
    static Toolchain discover() throws IOException {
        var home = configured("EF_MAVEN_HOME");
        var repo = configured("MAVEN_USER_HOME").resolve("repository");
        var java = Path.of(System.getProperty("java.home"), "bin",
                File.separatorChar == '\\' ? "java.exe" : "java");
        String version = "3.10.3";
        var core = home.resolve("lib/maven-core-" + version + ".jar");
        if (Runtime.version().feature() != 21 || !Files.isExecutable(java)
                || !Files.isDirectory(repo) || !Files.isRegularFile(core)) throw new IOException("Missing tools");
        Path launcher;
        try (var jars = Files.newDirectoryStream(home.resolve("boot"), "plexus-classworlds-*.jar")) {
            var it = jars.iterator();
            if (!it.hasNext()) throw new IOException("Missing launcher");
            launcher = it.next();
            if (it.hasNext()) throw new IOException("Multiple launchers");
        }
        String runtime = Runtime.version().toString();
        var components = new TreeMap<String,byte[]>();
        components.put("java", runtime.getBytes(UTF_8));
        components.put("vendor", System.getProperty("java.vendor").getBytes(UTF_8));
        components.put("arch", System.getProperty("os.arch").getBytes(UTF_8));
        components.put("maven", version.getBytes(UTF_8));
        components.put("collector", Manifest.VERSION.getBytes(UTF_8));
        components.put("profile", "classworlds-offline-v1".getBytes(UTF_8));
        for (Path file : List.of(core, launcher, home.resolve("bin/m2.conf"))) {
            components.put(file.getFileName().toString(), read(file, 8 * MIB));
        }
        return new Toolchain(java, home, launcher, repo, runtime, version, fingerprint(components));
    }

    private static Path configured(String key) throws IOException {
        String value = System.getenv(key);
        if (value == null || !Path.of(value).isAbsolute()) throw new IOException("Missing " + key);
        return Path.of(value).toRealPath();
    }

    // Equivalent of mvn.cmd with fixed arguments, no shell expansion or project-defined JVM flags.
    List<String> command(Path dir) {
        var args = new ArrayList<>(List.of(java.toString(), "-Xmx512m", "-classpath", launcher.toString(),
                "-Dclassworlds.conf=" + home.resolve("bin/m2.conf"), "-Dmaven.home=" + home,
                "-Dmaven.multiModuleProjectDirectory=" + dir, "-Dmaven.repo.local=" + repo,
                "org.codehaus.plexus.classworlds.launcher.Launcher"));
        args.addAll(Policy.COMMAND.subList(1, Policy.COMMAND.size()));
        return args;
    }
}
