package verigate;

import com.fasterxml.jackson.core.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.fasterxml.jackson.core.JsonToken.*;
import static verigate.IO.require;

/** Streaming path for fixed, ordered local records. Input never selects a Java type. */
final class RecordJson {
    private RecordJson() {}

    // Keep the full mapper for imports, alternative field orders and optional aliases.
    // A result is usable only when every token survives an independent round trip.
    static <T> Optional<T> ordered(byte[] bytes, Class<T> type) {
        require(bytes.length <= IO.MIB);
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            try (var in = IO.factory().createParser(text)) {
                in.nextToken();
                T value = type.cast(read(in, type));
                require(in.nextToken() == null);
                String encoded = render(value);
                if (!text.equals(encoded)) compare(text, encoded);
                return Optional.of(value);
            }
        } catch (ReflectiveOperationException | IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static void compare(String original, String encoded) throws IOException {
        try (var a = IO.factory().createParser(original); var b = IO.factory().createParser(encoded)) {
            while (a.nextToken() != null) {
                require(a.currentToken() == b.nextToken() && a.getText().equals(b.getText()));
            }
            require(b.nextToken() == null);
        }
    }

    private static Object read(JsonParser in, Type type) throws IOException, ReflectiveOperationException {
        if (type == String.class || type == UUID.class) {
            require(in.hasToken(VALUE_STRING));
            String s = in.getText();
            return type == String.class ? s : UUID.fromString(s);
        }
        if (type == int.class || type == long.class) {
            require(in.hasToken(VALUE_NUMBER_INT));
            if (type == int.class) return in.getIntValue();
            return in.getLongValue();
        }
        if (type == boolean.class) {
            require(in.hasToken(VALUE_TRUE) || in.hasToken(VALUE_FALSE));
            return in.getBooleanValue();
        }
        if (type instanceof ParameterizedType list && list.getRawType() == List.class) {
            require(in.hasToken(START_ARRAY));
            var items = new ArrayList<>();
            Type element = list.getActualTypeArguments()[0];
            while (in.nextToken() != END_ARRAY) items.add(read(in, element));
            return items;
        }
        if (!(type instanceof Class<?> record) || !record.isRecord()) throw new IOException("Not a record");
        require(in.hasToken(START_OBJECT));
        var fields = record.getRecordComponents();
        var args = new Object[fields.length];
        var types = new Class<?>[fields.length];
        for (int i = 0; i < fields.length; i++) {
            require(fields[i].getName().equals(in.nextFieldName()));
            in.nextToken();
            types[i] = fields[i].getType();
            args[i] = read(in, fields[i].getGenericType());
        }
        require(in.nextToken() == END_OBJECT);
        return record.getDeclaredConstructor(types).newInstance(args);
    }

    static String render(Object value) throws IOException {
        var text = new StringWriter();
        try (var out = IO.factory().createGenerator(text)) {
            write(out, value);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Cannot render local record", e);
        }
        return text.toString();
    }

    private static void write(JsonGenerator out, Object value) throws IOException, ReflectiveOperationException {
        switch (value) {
            case null -> out.writeNull();
            case String s -> out.writeString(s);
            case UUID id -> out.writeString(id.toString());
            case Enum<?> e -> out.writeString(e.name());
            case Integer i -> out.writeNumber(i);
            case Long l -> out.writeNumber(l);
            case Boolean b -> out.writeBoolean(b);
            case Collection<?> items -> {
                out.writeStartArray();
                for (Object item : items) write(out, item);
                out.writeEndArray();
            }
            case Map<?,?> map -> {
                out.writeStartObject();
                for (var entry : map.entrySet()) {
                    out.writeFieldName(entry.getKey().toString());
                    write(out, entry.getValue());
                }
                out.writeEndObject();
            }
            case Record r -> {
                out.writeStartObject();
                for (var component : r.getClass().getRecordComponents()) {
                    out.writeFieldName(component.getName());
                    write(out, component.getAccessor().invoke(r));
                }
                out.writeEndObject();
            }
            default -> throw new IOException("Unsupported output type");
        }
    }
}
