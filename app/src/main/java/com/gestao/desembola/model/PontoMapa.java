package com.gestao.desembola.model;

import java.math.BigDecimal;

/** Um gasto que tem coordenadas, pronto para virar marcador no mapa. */
public class PontoMapa {

    private final String idGasto;
    private final String descricao;
    private final BigDecimal valor;
    private final Categoria categoria;
    private final String data;          // yyyy-MM-dd
    private final String endereco;
    private final double latitude;
    private final double longitude;
    private final String origemCoordenada;

    public PontoMapa(String idGasto, String descricao, BigDecimal valor, Categoria categoria,
                     String data, String endereco, double latitude, double longitude,
                     String origemCoordenada) {
        this.idGasto = idGasto;
        this.descricao = descricao;
        this.valor = valor;
        this.categoria = categoria;
        this.data = data;
        this.endereco = endereco;
        this.latitude = latitude;
        this.longitude = longitude;
        this.origemCoordenada = origemCoordenada;
    }

    public String getIdGasto() { return idGasto; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValor() { return valor; }
    public Categoria getCategoria() { return categoria; }
    public String getData() { return data; }
    public String getEndereco() { return endereco; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getOrigemCoordenada() { return origemCoordenada; }
}
