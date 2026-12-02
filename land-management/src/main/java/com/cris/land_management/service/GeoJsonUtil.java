package com.cris.land_management.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Builds GeoJSON text without any JSON library, so it behaves the same on every Jackson version.
 * Geometry arrives from PostGIS (ST_AsGeoJSON) as ready-made JSON text and is placed in as it is.
 */
public final class GeoJsonUtil {

    private GeoJsonUtil() {
    }

    /** Wraps text in double quotes and escapes everything JSON requires. */
    public static String quote(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    /** Converts null, text, booleans, numbers, lists and maps to JSON text. */
    public static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String s) {
            return quote(s);
        }
        if (value instanceof Boolean b) {
            return b.toString();
        }
        if (value instanceof Number n) {
            if (n instanceof Double || n instanceof Float || n instanceof BigDecimal) {
                double d = n.doubleValue();
                if (Double.isNaN(d) || Double.isInfinite(d)) {
                    return "null";
                }
                return BigDecimal.valueOf(d).toPlainString();
            }
            return n.toString();
        }
        if (value instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : list) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(toJson(item));
                first = false;
            }
            return sb.append(']').toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(quote(String.valueOf(e.getKey()))).append(':').append(toJson(e.getValue()));
                first = false;
            }
            return sb.append('}').toString();
        }
        return quote(String.valueOf(value));
    }

    /**
     * A GeoJSON Feature.
     *
     * @param geometryJson geometry as JSON text, or null for a feature with no geometry
     * @param properties   attributes shown in popups and tables
     * @param bbox         optional [minLon, minLat, maxLon, maxLat]
     */
    public static String feature(String geometryJson, Map<String, Object> properties, List<Double> bbox) {
        StringBuilder sb = new StringBuilder("{\"type\":\"Feature\"");
        if (bbox != null && bbox.size() == 4 && noNulls(bbox)) {
            sb.append(",\"bbox\":").append(toJson(bbox));
        }
        sb.append(",\"properties\":").append(toJson(properties));
        sb.append(",\"geometry\":").append(geometryJson == null || geometryJson.isBlank() ? "null" : geometryJson);
        return sb.append('}').toString();
    }

    /** List.contains(null) throws on immutable lists, so check each item instead. */
    private static boolean noNulls(List<?> list) {
        for (Object o : list) {
            if (o == null) {
                return false;
            }
        }
        return true;
    }

    /** A GeoJSON FeatureCollection built from features that are already JSON text. */
    public static String featureCollection(List<String> features) {
        return "{\"type\":\"FeatureCollection\",\"features\":[" + String.join(",", features) + "]}";
    }
}
