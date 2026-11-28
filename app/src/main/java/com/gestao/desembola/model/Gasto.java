package com.gestao.desembola.model;

import java.math.BigDecimal;
import java.util.UUID;

public class Gasto {

    private String idGasto;
    private String idConsumo;
    private String descricao;
    private BigDecimal valor;
    private String data;
    private Categoria categoria;
    private TipoClassificacao tipo;

    public Gasto() { this.idGasto = UUID.randomUUID().toString(); }

    public Gasto(String descricao, BigDecimal valor, String data,
                 Categoria categoria, TipoClassificacao tipo) {
        this();
        this.descricao = descricao;
        this.valor = valor;
        this.data = data;
        this.categoria = categoria;
        this.tipo = tipo;
    }

    public String getIdGasto()   { return idGasto; }

    public void setIdGasto(String id) { this.idGasto = id; }

    public String getIdConsumo() { return idConsumo; }

    public void setIdConsumo(String id) { this.idConsumo = id; }

    public String getDescricao() { return descricao; }

    public void setDescricao(String d) { this.descricao = d; }

    public BigDecimal getValor() { return valor; }

    public void setValor(BigDecimal v) { this.valor = v; }

    public String getData()   { return data; }

    public void setData(String d) { this.data = d; }

    public Categoria getCategoria() { return categoria; }

    public void setCategoria(Categoria c) { this.categoria = c; }

    public TipoClassificacao getTipo() { return tipo; }

    public void setTipo(TipoClassificacao t) { this.tipo = t; }
}
