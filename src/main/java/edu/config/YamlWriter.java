package edu.config;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

final class YamlWriter {
    static String write(Map<String, Object> fields) {
        if (fields.isEmpty()) return "{}\n";
        StringBuilder yaml = new StringBuilder();
        fields.forEach((name, value) -> yaml.append(quote(name)).append(": ")
                .append(format(value)).append('\n'));
        return yaml.toString();
    }

    private static String format(Object value) {
        if (value instanceof String text) return quote(text);
        if (value instanceof BigInteger number) return number.toString();
        if (value instanceof List<?> items) {
            StringJoiner result = new StringJoiner(", ", "[", "]");
            for (Object item : items) result.add(format(item));
            return result.toString();
        }
        throw new IllegalArgumentException("Неизвестный тип значения");
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\t' -> result.append("\\t");
                default -> appendOrdinaryCharacter(result, c);
            }
        }
        return result.append('"').toString();
    }

    private static void appendOrdinaryCharacter(StringBuilder result, char character) {
        if (needsUnicodeEscape(character)) {
            result.append(String.format("\\u%04X", (int) character));
        } else {
            result.append(character);
        }
    }

    private static boolean needsUnicodeEscape(char character) {
        return Character.isISOControl(character)
                || character == '\u2028' || character == '\u2029'
                || character == '\uFEFF' || character == '\uFFFE'
                || character == '\uFFFF';
    }
}
