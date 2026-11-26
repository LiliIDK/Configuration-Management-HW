package edu.config;

import java.math.BigInteger;
import java.util.*;

final class Parser {
    private final String source;
    private final Map<String, Object> constants = new LinkedHashMap<>();
    private int pos;

    Parser(String source) {
        this.source = source.replace("\r\n", "\n").replace('\r', '\n');
    }

    Map<String, Object> parse() {
        skipLayout();
        while (pos < source.length()) {
            int start = pos;
            String name = readName();
            if (constants.containsKey(name)) {
                throw error(start, "Повторное объявление " + name);
            }
            expect("=");
            Object value = readValue();
            constants.put(name, value);
            if (pos < source.length() && !Character.isWhitespace(source.charAt(pos))
                    && source.charAt(pos) != '!') {
                throw error(pos, "Ожидался разделитель после значения");
            }
            skipLayout();
        }
        return constants;
    }

    private Object readValue() {
        skipLayout();
        if (take("0b") || take("0B")) return readNumber();
        if (take("\"")) return readString();
        if (take("array")) return readArray();
        if (take("@[")) return readReference();
        throw error(pos, "Ожидалось число, строка, массив или ссылка @[имя]");
    }

    private BigInteger readNumber() {
        int start = pos;
        while (pos < source.length() && (source.charAt(pos) == '0' || source.charAt(pos) == '1')) {
            pos++;
        }
        if (pos == start || (pos < source.length() && Character.isDigit(source.charAt(pos)))) {
            throw error(pos, "В двоичном числе допустимы только цифры 0 и 1");
        }
        return new BigInteger(source.substring(start, pos), 2);
    }

    private String readString() {
        int start = pos;
        while (pos < source.length() && source.charAt(pos) != '"' && source.charAt(pos) != '\n') {
            pos++;
        }
        int end = pos;
        if (!take("\"")) throw error(start - 1, "Незакрытая строка");
        return source.substring(start, end);
    }

    private Object readReference() {
        skipLayout();
        int start = pos;
        String name = readName();
        expect("]");
        if (!constants.containsKey(name)) throw error(start, "Неизвестная константа " + name);
        return constants.get(name);
    }

    private List<Object> readArray() {
        expect("(");
        skipLayout();
        List<Object> items = new ArrayList<>();
        if (take(")")) return items;
        while (true) {
            items.add(readValue());
            skipLayout();
            if (take(")")) return items;
            expect(",");
        }
    }

    private String readName() {
        int start = pos;
        if (pos == source.length() || !isLetter(source.charAt(pos))) {
            throw error(pos, "Имя должно начинаться с латинской буквы");
        }
        pos++;
        while (pos < source.length()) {
            char c = source.charAt(pos);
            if (!(isLetter(c) || c == '_' || (c >= '0' && c <= '9'))) break;
            pos++;
        }
        return source.substring(start, pos);
    }

    private static boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private void skipLayout() {
        while (pos < source.length()) {
            char c = source.charAt(pos);
            if (Character.isWhitespace(c)) {
                pos++;
            } else if (c == '!') {
                while (pos < source.length() && source.charAt(pos) != '\n') pos++;
            } else {
                break;
            }
        }
    }

    private boolean take(String token) {
        if (!source.startsWith(token, pos)) return false;
        pos += token.length();
        return true;
    }

    private void expect(String token) {
        skipLayout();
        if (!take(token)) throw error(pos, "Ожидалось '" + token + "'");
    }

    private IllegalArgumentException error(int at, String message) {
        int line = 1;
        int column = 1;
        for (int i = 0; i < at; i++) {
            if (source.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        return new IllegalArgumentException("строка " + line + ", столбец " + column + ": " + message);
    }
}
