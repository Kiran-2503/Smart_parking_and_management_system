package com.smartpark.util;

import jakarta.servlet.http.HttpServletRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight, dependency-free JSON object parser for Servlet request bodies.
 */
public final class JsonRequestUtil {

    private JsonRequestUtil() {
    }

    public static String readBody(HttpServletRequest request) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    public static Map<String, Object> parseJsonObject(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Request body must be a valid JSON object.");
        }
        Parser parser = new Parser(json);
        Map<String, Object> result = parser.parseObject();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) {
            throw new IllegalArgumentException("Unexpected trailing characters in JSON body.");
        }
        return result;
    }

    public static String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof String s) {
            return s;
        }
        throw new IllegalArgumentException("Field '" + key + "' must be a string.");
    }

    public static Boolean getBoolean(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Boolean b) {
            return b;
        }
        throw new IllegalArgumentException("Field '" + key + "' must be a boolean.");
    }

    public static BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        if (val instanceof String s && !s.isBlank()) {
            try {
                return new BigDecimal(s.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Field '" + key + "' must be a valid number.");
            }
        }
        throw new IllegalArgumentException("Field '" + key + "' must be a number.");
    }

    public static Integer getInteger(Map<String, Object> map, String key) {
        BigDecimal bd = getBigDecimal(map, key);
        if (bd == null) {
            return null;
        }
        try {
            return bd.intValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Field '" + key + "' must be an integer.");
        }
    }

    public static List<String> getStringList(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof String rawArray && rawArray.startsWith("[")) {
            Parser p = new Parser(rawArray);
            return p.parseStringArray();
        }
        throw new IllegalArgumentException("Field '" + key + "' must be an array of strings.");
    }

    private static final class Parser {
        private final String src;
        private int pos = 0;

        Parser(String src) {
            this.src = src;
        }

        boolean isAtEnd() {
            return pos >= src.length();
        }

        void skipWhitespace() {
            while (!isAtEnd() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }

        Map<String, Object> parseObject() {
            skipWhitespace();
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                skipWhitespace();
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek('}')) {
                    pos++;
                    break;
                } else {
                    throw new IllegalArgumentException("Invalid JSON syntax near position " + pos);
                }
            }
            return map;
        }

        Object parseValue() {
            skipWhitespace();
            if (isAtEnd()) {
                throw new IllegalArgumentException("Unexpected end of JSON.");
            }
            char c = src.charAt(pos);
            if (c == '"') {
                return parseString();
            }
            if (c == '{' || c == '[') {
                return captureRawComposite();
            }
            if (src.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (src.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            if (src.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            if (c == '-' || Character.isDigit(c)) {
                return parseNumber();
            }
            throw new IllegalArgumentException("Unexpected token in JSON near position " + pos);
        }

        String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (!isAtEnd()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (isAtEnd()) {
                        throw new IllegalArgumentException("Unterminated escape sequence.");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > src.length()) {
                                throw new IllegalArgumentException("Invalid unicode escape.");
                            }
                            sb.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape character: \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string.");
        }

        BigDecimal parseNumber() {
            int start = pos;
            if (peek('-')) pos++;
            while (!isAtEnd() && Character.isDigit(src.charAt(pos))) pos++;
            if (!isAtEnd() && src.charAt(pos) == '.') {
                pos++;
                while (!isAtEnd() && Character.isDigit(src.charAt(pos))) pos++;
            }
            if (!isAtEnd() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                pos++;
                if (!isAtEnd() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) pos++;
                while (!isAtEnd() && Character.isDigit(src.charAt(pos))) pos++;
            }
            try {
                return new BigDecimal(src.substring(start, pos));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid JSON number.");
            }
        }

        List<String> parseStringArray() {
            skipWhitespace();
            expect('[');
            List<String> items = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return items;
            }
            while (true) {
                skipWhitespace();
                items.add(parseString());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek(']')) {
                    pos++;
                    break;
                } else {
                    throw new IllegalArgumentException("Invalid JSON array syntax near position " + pos);
                }
            }
            return items;
        }

        String captureRawComposite() {
            int start = pos;
            char open = src.charAt(pos);
            char close = open == '{' ? '}' : ']';
            int depth = 0;
            boolean inString = false;
            while (!isAtEnd()) {
                char c = src.charAt(pos++);
                if (c == '"' && (pos < 2 || src.charAt(pos - 2) != '\\')) {
                    inString = !inString;
                } else if (!inString) {
                    if (c == open) depth++;
                    else if (c == close) {
                        depth--;
                        if (depth == 0) {
                            return src.substring(start, pos);
                        }
                    }
                }
            }
            throw new IllegalArgumentException("Unterminated composite JSON value.");
        }

        void expect(char expected) {
            if (isAtEnd() || src.charAt(pos) != expected) {
                throw new IllegalArgumentException("Expected '" + expected + "' near position " + pos);
            }
            pos++;
        }

        boolean peek(char expected) {
            return !isAtEnd() && src.charAt(pos) == expected;
        }
    }
}
