package com.cris.land_management.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Small JSON reader with no library dependency (same approach as GeoJsonUtil), so it behaves the
 * same on Jackson 2 and Jackson 3. Objects become LinkedHashMap (field order kept), arrays become
 * ArrayList, numbers become BigDecimal (value never changed), JSON null becomes null.
 */
public final class MiniJson {

    private final String s;
    private int i;

    private MiniJson(String s) {
        this.s = s;
    }

    public static Object parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("empty");
        }
        MiniJson p = new MiniJson(text);
        p.skipWs();
        if (p.i < p.s.length() && p.s.charAt(p.i) == '\uFEFF') {
            p.i++;
        }
        Object v = p.value();
        p.skipWs();
        if (p.i != p.s.length()) {
            throw new IllegalArgumentException("trailing data");
        }
        return v;
    }

    private Object value() {
        skipWs();
        if (i >= s.length()) {
            throw new IllegalArgumentException("unexpected end");
        }
        char c = s.charAt(i);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true"); return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null"); return null;
            default: return number();
        }
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<>();
        i++; // {
        skipWs();
        if (peek() == '}') { i++; return m; }
        while (true) {
            skipWs();
            if (peek() != '"') throw new IllegalArgumentException("key expected");
            String k = string();
            skipWs();
            if (peek() != ':') throw new IllegalArgumentException("':' expected");
            i++;
            m.put(k, value());
            skipWs();
            char c = peek();
            i++;
            if (c == '}') return m;
            if (c != ',') throw new IllegalArgumentException("',' expected");
        }
    }

    private List<Object> array() {
        List<Object> l = new ArrayList<>();
        i++; // [
        skipWs();
        if (peek() == ']') { i++; return l; }
        while (true) {
            l.add(value());
            skipWs();
            char c = peek();
            i++;
            if (c == ']') return l;
            if (c != ',') throw new IllegalArgumentException("',' expected");
        }
    }

    private String string() {
        StringBuilder sb = new StringBuilder();
        i++; // opening quote
        while (true) {
            if (i >= s.length()) throw new IllegalArgumentException("unterminated string");
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c != '\\') { sb.append(c); continue; }
            if (i >= s.length()) throw new IllegalArgumentException("bad escape");
            char e = s.charAt(i++);
            switch (e) {
                case '"': sb.append('"'); break;
                case '\\': sb.append('\\'); break;
                case '/': sb.append('/'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    if (i + 4 > s.length()) throw new IllegalArgumentException("bad unicode");
                    sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                    break;
                default: throw new IllegalArgumentException("bad escape");
            }
        }
    }

    private Object number() {
        int start = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (start == i) throw new IllegalArgumentException("unexpected character");
        return new BigDecimal(s.substring(start, i));
    }

    private void expect(String word) {
        if (!s.startsWith(word, i)) throw new IllegalArgumentException("unexpected token");
        i += word.length();
    }

    private char peek() {
        if (i >= s.length()) throw new IllegalArgumentException("unexpected end");
        return s.charAt(i);
    }

    private void skipWs() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }
}
