package com.gestao.desembola.model;

/** Onde um gasto foi feito. Tudo é opcional; latitude/longitude podem ser nulas. */
public class LocalGasto {

    public static final String ORIGEM_GPS = "GPS";
    public static final String ORIGEM_CEP = "CEP";

    private String idGasto;
    private String cep = "";
    private String logradouro = "";
    private String numero = "";
    private String bairro = "";
    private String localidade = "";
    private String uf = "";
    private Double latitude;
    private Double longitude;
    private String origemCoordenada;

    public String getIdGasto() { return idGasto; }
    public void setIdGasto(String v) { this.idGasto = v; }

    public String getCep() { return cep; }
    public void setCep(String v) { this.cep = v == null ? "" : v; }

    public String getLogradouro() { return logradouro; }
    public void setLogradouro(String v) { this.logradouro = v == null ? "" : v; }

    public String getNumero() { return numero; }
    public void setNumero(String v) { this.numero = v == null ? "" : v; }

    public String getBairro() { return bairro; }
    public void setBairro(String v) { this.bairro = v == null ? "" : v; }

    public String getLocalidade() { return localidade; }
    public void setLocalidade(String v) { this.localidade = v == null ? "" : v; }

    public String getUf() { return uf; }
    public void setUf(String v) { this.uf = v == null ? "" : v; }

    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getOrigemCoordenada() { return origemCoordenada; }

    public void setCoordenadas(Double lat, Double lon, String origem) {
        this.latitude = lat;
        this.longitude = lon;
        this.origemCoordenada = (lat == null || lon == null) ? null : origem;
    }

    public boolean temCoordenadas() { return latitude != null && longitude != null; }

    /** true se há algo para gravar (senão o local do gasto é removido). */
    public boolean temConteudo() {
        return !cep.isEmpty() || !logradouro.isEmpty() || !bairro.isEmpty()
                || !localidade.isEmpty() || temCoordenadas();
    }

    /** "Rua X, 12 - Bairro, Cidade - UF" (partes vazias são omitidas). */
    public String enderecoResumido() {
        StringBuilder sb = new StringBuilder();
        if (!logradouro.isEmpty()) {
            sb.append(logradouro);
            if (!numero.isEmpty()) sb.append(", ").append(numero);
        }
        if (!bairro.isEmpty()) sb.append(sb.length() > 0 ? " - " : "").append(bairro);
        if (!localidade.isEmpty()) {
            sb.append(sb.length() > 0 ? ", " : "").append(localidade);
            if (!uf.isEmpty()) sb.append(" - ").append(uf);
        }
        return sb.toString();
    }
}
