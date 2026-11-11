package com.rafa.justmutuals.shared;

/**
 * Utilidades geograficas: distancia Haversine y caja delimitadora para prefiltrar en BD.
 */
public final class Geo {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double KM_PER_DEGREE_LAT = 111.32;

    private Geo() {
    }

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Redondea a 1 decimal; nunca exponemos coordenadas exactas de otros usuarios. */
    public static double roundKm(double km) {
        return Math.max(0.1, Math.round(km * 10.0) / 10.0);
    }

    public static BoundingBox box(double lat, double lon, double radiusKm) {
        double dLat = radiusKm / KM_PER_DEGREE_LAT;
        double cos = Math.max(0.01, Math.cos(Math.toRadians(lat)));
        double dLon = Math.min(180, radiusKm / (KM_PER_DEGREE_LAT * cos));
        return new BoundingBox(
                Math.max(-90, lat - dLat), Math.min(90, lat + dLat),
                Math.max(-180, lon - dLon), Math.min(180, lon + dLon));
    }

    public record BoundingBox(double minLat, double maxLat, double minLon, double maxLon) {
    }
}
