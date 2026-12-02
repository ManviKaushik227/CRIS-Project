package com.cris.land_management.service;

/** Converts the area units used in the land register to square metres. */
public final class AreaUnits {

    public static final double SQM_PER_HECTARE = 10_000.0;
    public static final double SQM_PER_ACRE = 4046.8564224;

    private AreaUnits() {
    }

    /**
     * Square metres for an area and its unit, or null when the unit is not one we know.
     * The unit text is matched loosely, so "SQ_METER", "sq meter" and "Sq. Meters" all work.
     */
    public static Double toSqm(Double area, String unit) {
        if (area == null || unit == null) {
            return null;
        }
        String u = unit.toLowerCase().replaceAll("[^a-z0-9]", "");
        double factor = switch (u) {
            case "hectare", "hectares", "ha" -> SQM_PER_HECTARE;
            case "acre", "acres" -> SQM_PER_ACRE;
            case "sqm", "sqmeter", "sqmeters", "sqmetre", "sqmetres",
                 "squaremeter", "squaremeters", "squaremetre", "squaremetres", "m2" -> 1.0;
            case "sqft", "sqfeet", "squarefeet", "squarefoot" -> 0.09290304;
            case "sqkm", "squarekilometer", "squarekilometers", "squarekilometre", "squarekilometres" -> 1_000_000.0;
            default -> -1.0;
        };
        return factor < 0 ? null : area * factor;
    }

    public static double round(double value, int decimals) {
        double scale = Math.pow(10, decimals);
        return Math.round(value * scale) / scale;
    }

    public static Double round(Double value, int decimals) {
        return value == null ? null : round(value.doubleValue(), decimals);
    }
}
