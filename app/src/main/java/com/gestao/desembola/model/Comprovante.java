package com.gestao.desembola.model;


public class Comprovante {

    public static final String TIPO_FOTO = "FOTO";
    public static final String TIPO_VIDEO = "VIDEO";

    private long id;
    private String idUsuario;
    private String tipo;
    private Natureza natureza;
    private OrigemLancamento origem;
    private String idLancamento;
    private String caminho;
    private String descricao;
    private String dataCriacao;

    private String descricaoLancamento;
    public Comprovante(String idUsuario, String tipo, OrigemLancamento origem, String idLancamento,
                       String caminho, String descricao, String dataCriacao) {
        this.idUsuario = idUsuario;
        this.tipo = tipo;
        this.origem = origem;
        this.natureza = origem.getNatureza();
        this.idLancamento = idLancamento;
        this.caminho = caminho;
        this.descricao = descricao;
        this.dataCriacao = dataCriacao;
    }
    public Comprovante(long id, String idUsuario, String tipo, OrigemLancamento origem, String idLancamento,
                       String caminho, String descricao, String dataCriacao) {
        this(idUsuario, tipo, origem, idLancamento, caminho, descricao, dataCriacao);
        this.id = id;
    }

    public boolean isFoto() { return TIPO_FOTO.equals(tipo); }

    public long getId() { return id; }

    public String getIdUsuario() { return idUsuario; }

    public String getTipo() { return tipo; }

    public Natureza getNatureza() { return natureza; }

    public OrigemLancamento getOrigem() { return origem; }

    public String getIdLancamento() { return idLancamento; }

    public String getCaminho() { return caminho; }

    public String getDescricao() { return descricao; }

    public String getDataCriacao() { return dataCriacao; }

    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getDescricaoLancamento() { return descricaoLancamento; }

    public void setDescricaoLancamento(String d) { this.descricaoLancamento = d; }
}
