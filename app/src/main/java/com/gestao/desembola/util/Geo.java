package com.gestao.desembola.util;

/** Cálculos geográficos (apostila de mapas, seção 7.6). */
public final class Geo {

    /** Raio médio da Terra, em km (o mesmo valor da apostila). */
    private static final double RAIO_TERRA_KM = 6371.0088;

    private Geo() {}

    /** Distância em linha reta (fórmula de Haversine), em km. Não é distância por ruas. */
    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * RAIO_TERRA_KM * Math.asin(Math.sqrt(h));
    }

    public static double haversineMetros(double lat1, double lng1, double lat2, double lng2) {
        return haversineKm(lat1, lng1, lat2, lng2) * 1000.0;
    }

    /** 6 casas decimais (~0,11 m) é o limite prático dos celulares; mais que isso é falsa precisão. */
    public static double arredondar6(double graus) {
        return Math.round(graus * 1_000_000d) / 1_000_000d;
    }
}
