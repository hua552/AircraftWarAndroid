package com.example.aircraftwarserver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Minimal strict JSON reader and writer for the server's protocol objects. */
final class JsonUtil {
    private static final Pattern TOKEN = Pattern.compile(
            "[ \\t\\r\\n]*(?:([{}\\[\\]:,])|(\"(?:[^\"\\\\\\x00-\\x1f]|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*\")"
                    + "|(-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)|(true|false|null))");

    private JsonUtil() {
    }

    static Map<String, Object> parseObject(String json) {
        Parser parser = new Parser(json);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!(value instanceof Map<?, ?>) || !parser.atEnd()) {
            throw invalid();
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) value;
        return result;
    }

    static String stringify(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean
                || value instanceof Integer || value instanceof Long) {
            return value instanceof String ? quote((String) value) : String.valueOf(value);
        }
        if (value instanceof Map<?, ?>) {
            StringJoiner fields = new StringJoiner(",", "{", "}");
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!(entry.getKey() instanceof String)) {
                    throw new IllegalArgumentException("JSON object keys must be strings");
                }
                fields.add(quote((String) entry.getKey()) + ":" + stringify(entry.getValue()));
            }
            return fields.toString();
        }
        if (value instanceof Iterable<?>) {
            StringJoiner items = new StringJoiner(",", "[", "]");
            for (Object item : (Iterable<?>) value) {
                items.add(stringify(item));
            }
            return items.toString();
        }
        throw new IllegalArgumentException("Unsupported JSON value");
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder().append('"');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"': result.append("\\\""); break;
                case '\\': result.append("\\\\"); break;
                case '\b': result.append("\\b"); break;
                case '\f': result.append("\\f"); break;
                case '\n': result.append("\\n"); break;
                case '\r': result.append("\\r"); break;
                case '\t': result.append("\\t"); break;
                default:
                    if (ch < 0x20) {
                        result.append(String.format("\\u%04x", (int) ch));
                    } else {
                        result.append(ch);
                    }
            }
        }
        return result.append('"').toString();
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid JSON object");
    }

    static final class NumberToken {
        final String text;

        NumberToken(String text) {
            this.text = text;
        }
    }

    private static final class Parser {
        private final String source;
        private final Matcher matcher;
        private int position;

        Parser(String source) {
            this.source = source;
            matcher = TOKEN.matcher(source);
        }

        Object parseValue() {
            skipWhitespace();
            if (position >= source.length()) {
                throw invalid();
            }
            matcher.region(position, source.length());
            if (!matcher.lookingAt()) {
                throw invalid();
            }
            String punctuation = matcher.group(1);
            String string = matcher.group(2);
            String number = matcher.group(3);
            String literal = matcher.group(4);
            position = matcher.end();

            if (string != null) {
                return unquote(string);
            }
            if (number != null) {
                return new NumberToken(number);
            }
            if (literal != null) {
                return literal.equals("null") ? null : Boolean.valueOf(literal);
            }
            if ("{".equals(punctuation)) {
                return parseObjectValue();
            }
            if ("[".equals(punctuation)) {
                return parseArrayValue();
            }
            throw invalid();
        }

        private Map<String, Object> parseObjectValue() {
            Map<String, Object> object = new LinkedHashMap<>();
            skipWhitespace();
            if (consume('}')) {
                return object;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                object.put(key, parseValue());
                skipWhitespace();
                if (consume('}')) {
                    return object;
                }
                expect(',');
            }
        }

        private List<Object> parseArrayValue() {
            List<Object> array = new ArrayList<>();
            skipWhitespace();
            if (consume(']')) {
                return array;
            }
            while (true) {
                array.add(parseValue());
                skipWhitespace();
                if (consume(']')) {
                    return array;
                }
                expect(',');
            }
        }

        private String parseString() {
            matcher.region(position, source.length());
            if (!matcher.lookingAt() || matcher.group(2) == null) {
                throw invalid();
            }
            String value = matcher.group(2);
            position = matcher.end();
            return unquote(value);
        }

        private void expect(char expected) {
            skipWhitespace();
            if (!consume(expected)) {
                throw invalid();
            }
        }

        private boolean consume(char expected) {
            if (position < source.length() && source.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (position < source.length()) {
                char ch = source.charAt(position);
                if (ch != ' ' && ch != '\t' && ch != '\r' && ch != '\n') {
                    return;
                }
                position++;
            }
        }

        boolean atEnd() {
            return position == source.length();
        }
    }

    private static String unquote(String token) {
        StringBuilder result = new StringBuilder();
        for (int i = 1; i < token.length() - 1; i++) {
            char ch = token.charAt(i);
            if (ch != '\\') {
                result.append(ch);
                continue;
            }
            switch (token.charAt(++i)) {
                case '"': result.append('"'); break;
                case '\\': result.append('\\'); break;
                case '/': result.append('/'); break;
                case 'b': result.append('\b'); break;
                case 'f': result.append('\f'); break;
                case 'n': result.append('\n'); break;
                case 'r': result.append('\r'); break;
                case 't': result.append('\t'); break;
                case 'u':
                    result.append((char) Integer.parseInt(token.substring(i + 1, i + 5), 16));
                    i += 4;
                    break;
                default: throw invalid();
            }
        }
        return result.toString();
    }
}
