package com.cris.land_management.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A report as plain columns + rows, built from one fresh API response. It is only ever held in
 * memory for the duration of a request: nothing here is stored anywhere.
 *
 * Every field the API returns becomes a column (union across all rows, in first-seen order).
 * Nested objects are flattened into dotted columns (a.b.c); arrays inside a row are shown as a
 * compact text value so no data is dropped.
 */
public final class ReportTable {

    private final List<String> columns;
    private final List<Map<String, String>> rows;

    private ReportTable(List<String> columns, List<Map<String, String>> rows) {
        this.columns = columns;
        this.rows = rows;
    }

    public List<String> getColumns() { return columns; }
    public List<Map<String, String>> getRows() { return rows; }
    public boolean isEmpty() { return rows.isEmpty(); }

    /** Builds a table from parsed JSON. Finds the record list whether the root is a list or an object. */
    public static ReportTable fromJson(Object root) {
        List<Object> records = findRecords(root);
        Set<String> cols = new LinkedHashSet<>();
        List<Map<String, String>> rows = new ArrayList<>();
        for (Object rec : records) {
            Map<String, String> flat = new LinkedHashMap<>();
            if (rec instanceof Map<?, ?> m) {
                flatten("", m, flat);
            } else {
                flat.put("value", display(rec));
            }
            cols.addAll(flat.keySet());
            rows.add(flat);
        }
        return new ReportTable(new ArrayList<>(cols), rows);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> findRecords(Object root) {
        if (root == null) {
            return List.of();
        }
        if (root instanceof List<?> l) {
            return (List<Object>) l;
        }
        if (root instanceof Map<?, ?> m) {
            // Prefer a list of records inside a wrapper object (e.g. {"status":..,"data":[..]}).
            Object best = null;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (e.getValue() instanceof List<?> l && (best == null || l.size() > ((List<?>) best).size())) {
                    best = l;
                }
            }
            if (best != null) {
                return (List<Object>) best;
            }
            // A wrapper holding one record object, e.g. {"data": {...}}.
            if (m.size() == 1 && m.values().iterator().next() instanceof Map<?, ?>) {
                return List.of(m.values().iterator().next());
            }
            // The object itself is the single record.
            return m.isEmpty() ? List.of() : List.of(m);
        }
        return List.of(root);
    }

    private static void flatten(String prefix, Map<?, ?> m, Map<String, String> out) {
        for (Map.Entry<?, ?> e : m.entrySet()) {
            String key = prefix.isEmpty() ? String.valueOf(e.getKey()) : prefix + "." + e.getKey();
            Object v = e.getValue();
            if (v instanceof Map<?, ?> nested && !nested.isEmpty()) {
                flatten(key, nested, out);
            } else {
                out.put(key, display(v));
            }
        }
    }

    private static String display(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof BigDecimal bd) {
            return bd.toPlainString();
        }
        if (v instanceof List<?> l) {
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < l.size(); k++) {
                if (k > 0) sb.append("; ");
                Object item = l.get(k);
                if (item instanceof Map<?, ?> m) {
                    Map<String, String> f = new LinkedHashMap<>();
                    flatten("", m, f);
                    StringBuilder one = new StringBuilder();
                    for (Map.Entry<String, String> fe : f.entrySet()) {
                        if (one.length() > 0) one.append(", ");
                        one.append(fe.getKey()).append(": ").append(fe.getValue());
                    }
                    sb.append(one);
                } else {
                    sb.append(display(item));
                }
            }
            return sb.toString();
        }
        if (v instanceof Map<?, ?>) {
            return "";
        }
        if (v instanceof String str) {
            return formatIsoDate(str);
        }
        return String.valueOf(v);
    }

    private static final java.util.regex.Pattern ISO_DATE =
            java.util.regex.Pattern.compile("^(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}:\\d{2}(?::\\d{2})?).*)?$");

    /** 2025-03-14 or 2025-03-14T10:30:00 -> 14-03-2025 (with time kept if present). Other text is untouched. */
    private static String formatIsoDate(String s) {
        java.util.regex.Matcher m = ISO_DATE.matcher(s);
        if (!m.matches()) {
            return s;
        }
        String d = m.group(3) + "-" + m.group(2) + "-" + m.group(1);
        return m.group(4) == null ? d : d + " " + m.group(4);
    }

    /** Readable column heading: appln_id / applnId -> "Appln Id"; nested a.b -> "A / B". */
    public static String label(String column) {
        String[] parts = column.split("\\.");
        StringBuilder out = new StringBuilder();
        for (int p = 0; p < parts.length; p++) {
            if (p > 0) out.append(" / ");
            String spaced = parts[p].replaceAll("([a-z0-9])([A-Z])", "$1 $2").replace('_', ' ').trim();
            boolean upper = true;
            for (char c : spaced.toCharArray()) {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = c == ' ';
            }
        }
        return out.toString();
    }
}
