package verigate;

import com.fasterxml.jackson.core.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.*;
import java.util.*;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

final class IO {
    static final int MIB = 1024 * 1024;
    private static final JsonFactory FACTORY = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .streamReadConstraints(StreamReadConstraints.builder()
                .maxNestingDepth(16).maxNumberLength(32).maxStringLength(MIB).build()).build();

    static JsonFactory factory() { return FACTORY; }

    static final class Mapper {
        static final ObjectMapper JSON = JsonMapper.builder(FACTORY.copy())
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                    DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES,
                    DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
                    DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES).build();
    }

    static void require(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Invalid evidence or configuration");
    }

    static <T> T decode(byte[] bytes, Class<T> type) {
        if (type == Policy.Declaration.class
                || type == Store.Registration.class
                || type == Store.Start.class
                || type == Store.End.class
                || type == Manifest.Execution.class
                || type == Imports.Claim.class) {

            var ordered = RecordJson.ordered(bytes, type);

            if (ordered.isPresent()) {
                return ordered.get();
            }
        }

        return mapped(bytes, type);
    }

    static <T> T mapped(byte[] bytes, Class<T> type) {
        try {
            require(bytes.length <= MIB);
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            T value = Mapper.JSON.readValue(text, type);
            require(value != null && Mapper.JSON.readTree(encode(value)).equals(Mapper.JSON.readTree(text)));
            return value;
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid JSON", e);
        }
    }

    static byte[] encode(Object value) throws IOException {
        return Mapper.JSON.writeValueAsBytes(value);
    }

    static String sha(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String fingerprint(Map<String,byte[]> parts) throws IOException {
        var buf = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(buf)) {
            for (var entry : new TreeMap<>(parts).entrySet()) {
                for (var field : List.of(entry.getKey().getBytes(StandardCharsets.UTF_8), entry.getValue())) {
                    out.writeLong(field.length);
                    out.write(field);
                }
            }
        }
        return sha(buf.toByteArray());
    }

    // Call for each component below a trusted root, including directories.
    static Path safe(Path path) throws IOException {
        var attrs = Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS);
        require(!attrs.isSymbolicLink() && !attrs.isOther()
            && (attrs.isRegularFile() || attrs.isDirectory())
            && path.toRealPath().equals(path.toRealPath(NOFOLLOW_LINKS)));
        return path;
    }

    static Path localDirectory(Path path) throws IOException {
        require(!path.toString().startsWith("\\\\"));
        Path absolute = path.toAbsolutePath();
        Path component = absolute.getRoot();
        for (Path name : absolute) {
            require(!name.toString().equals(".."));
            if (name.toString().equals(".")) continue;
            component = safe(component.resolve(name));
        }
        require(Files.isDirectory(component, NOFOLLOW_LINKS));
        return component;
    }

    static Path directory(Path path) throws IOException {
        if (Files.notExists(path, NOFOLLOW_LINKS)) Files.createDirectory(path);
        require(Files.isDirectory(safe(path), NOFOLLOW_LINKS));
        return path;
    }

    static byte[] read(Path path, int max) throws IOException {
        require(Files.isRegularFile(safe(path), NOFOLLOW_LINKS) && Files.size(path) <= max);
        try (var stream = Files.newInputStream(path, NOFOLLOW_LINKS)) {
            var bytes = stream.readNBytes(max + 1);
            require(bytes.length <= max);
            return bytes;
        }
    }

    static void publish(Path dest, byte[] bytes) throws IOException {
        require(Files.notExists(dest, NOFOLLOW_LINKS));
        var tmp = Files.createTempFile(safe(dest.getParent()), ".writing-", ".tmp");
        Files.write(tmp, bytes, StandardOpenOption.WRITE, StandardOpenOption.SYNC, NOFOLLOW_LINKS);
        Files.move(tmp, dest, StandardCopyOption.ATOMIC_MOVE);
    }
}
