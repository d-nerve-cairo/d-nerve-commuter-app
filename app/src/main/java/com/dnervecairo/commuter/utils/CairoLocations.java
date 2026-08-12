package com.dnervecairo.commuter.utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Cairo neighborhood coordinate lookup table.
 * Used to convert text search queries into GPS coordinates
 * for proximity-based route filtering.
 *
 * Coordinates are center-points of each neighborhood.
 * Source: extracted from D-Nerve route database + Google Maps.
 */
public class CairoLocations {

    private static final Map<String, double[]> LOCATIONS = new HashMap<>();

    static {
        // Format: name → {latitude, longitude}
        // From route database
        LOCATIONS.put("dokki", new double[]{30.0392, 31.2125});
        LOCATIONS.put("mohandessin", new double[]{30.0609, 31.2003});
        LOCATIONS.put("tahrir", new double[]{30.0444, 31.2357});
        LOCATIONS.put("tahrir square", new double[]{30.0444, 31.2357});
        LOCATIONS.put("giza", new double[]{30.0131, 31.2089});
        LOCATIONS.put("giza square", new double[]{30.0131, 31.2089});
        LOCATIONS.put("6th october", new double[]{29.9389, 30.9167});
        LOCATIONS.put("6th october city", new double[]{29.9389, 30.9167});
        LOCATIONS.put("ramses", new double[]{30.0619, 31.2466});
        LOCATIONS.put("ramses square", new double[]{30.0619, 31.2466});
        LOCATIONS.put("shubra", new double[]{30.0986, 31.2422});
        LOCATIONS.put("imbaba", new double[]{30.0758, 31.2078});
        LOCATIONS.put("ataba", new double[]{30.0531, 31.2469});
        LOCATIONS.put("ataba square", new double[]{30.0531, 31.2469});
        LOCATIONS.put("maadi", new double[]{29.9602, 31.2569});
        LOCATIONS.put("helwan", new double[]{29.85, 31.334});
        LOCATIONS.put("heliopolis", new double[]{30.0866, 31.3225});
        LOCATIONS.put("new cairo", new double[]{30.03, 31.47});
        LOCATIONS.put("nasr city", new double[]{30.0511, 31.3656});
        LOCATIONS.put("zeitoun", new double[]{30.1167, 31.3});
        LOCATIONS.put("dar el salam", new double[]{29.9833, 31.2417});
        LOCATIONS.put("ain shams", new double[]{30.1311, 31.3194});
        LOCATIONS.put("abbassia", new double[]{30.0722, 31.2833});

        // Additional common Cairo neighborhoods
        LOCATIONS.put("zamalek", new double[]{30.0616, 31.2185});
        LOCATIONS.put("garden city", new double[]{30.0375, 31.2316});
        LOCATIONS.put("downtown", new double[]{30.0459, 31.2386});
        LOCATIONS.put("old cairo", new double[]{30.0063, 31.2297});
        LOCATIONS.put("sayeda zeinab", new double[]{30.0292, 31.2361});
        LOCATIONS.put("el marg", new double[]{30.1522, 31.3350});
        LOCATIONS.put("el matariya", new double[]{30.1211, 31.3133});
        LOCATIONS.put("shorouk", new double[]{30.1167, 31.6167});
        LOCATIONS.put("obour", new double[]{30.2167, 31.4833});
        LOCATIONS.put("fifth settlement", new double[]{30.0074, 31.4913});
        LOCATIONS.put("rehab", new double[]{30.0589, 31.4914});
        LOCATIONS.put("15 may", new double[]{29.8500, 31.2417});
        LOCATIONS.put("haram", new double[]{29.9894, 31.1919});
        LOCATIONS.put("faisal", new double[]{30.0167, 31.1833});
        LOCATIONS.put("pyramids", new double[]{29.9792, 31.1342});
        LOCATIONS.put("giza pyramids", new double[]{29.9792, 31.1342});
    }

    /**
     * Look up coordinates for a Cairo neighborhood name.
     * Case-insensitive partial matching.
     *
     * @return double[]{lat, lon} or null if not found
     */
    public static double[] getCoordinates(String query) {
        if (query == null || query.trim().isEmpty()) return null;

        String lower = query.trim().toLowerCase();

        // Exact match first
        if (LOCATIONS.containsKey(lower)) {
            return LOCATIONS.get(lower);
        }

        // Partial match — find first key that contains the query or vice versa
        for (Map.Entry<String, double[]> entry : LOCATIONS.entrySet()) {
            if (entry.getKey().contains(lower) || lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        return null;
    }

    /**
     * Calculate Haversine distance between two points in km.
     */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.asin(Math.sqrt(a));
    }

    /**
     * Estimate road distance from straight-line distance.
     * Uses 1.35x factor for Cairo's street grid.
     */
    public static double roadDistanceKm(double straightLineKm) {
        return straightLineKm * 1.35;
    }

    /**
     * Estimate walking time in minutes.
     * Average walking speed: 5 km/h.
     *
     * @param roadDistanceKm road-adjusted distance in km
     * @return walking time in minutes
     */
    public static int walkingTimeMinutes(double roadDistanceKm) {
        return (int) Math.ceil((roadDistanceKm / 5.0) * 60);
    }
}
