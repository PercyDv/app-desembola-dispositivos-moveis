package com.gestao.desembola.model;

import java.math.BigDecimal;
import java.util.UUID;

public class Saldo {

    private String idSaldo;
    private String idConsumo;
    private String descricao;
    private BigDecimal valor;
    private TipoClassificacao tipo;

    public Saldo() { this.idSaldo = UUID.randomUUID().toString(); }

    public Saldo(String descricao, BigDecimal valor, TipoClassificacao tipo) {
        this();
        this.descricao = descricao;
        this.valor = valor;
        this.tipo = tipo;
    }

    public String getIdSaldo()   { return idSaldo; }

    public void setIdSaldo(String id) { this.idSaldo = id; }

    public String getIdConsumo() { return idConsumo; }

    public void setIdConsumo(String id) { this.idConsumo = id; }

    public String getDescricao() { return descricao; }

    public void setDescricao(String descricao) { this.descricao = descricao; }

    public BigDecimal getValor() { return valor; }

    public void setValor(BigDecimal valor) { this.valor = valor; }

    public TipoClassificacao getTipo() { return tipo; }

    public void setTipo(TipoClassificacao tipo) { this.tipo = tipo; }
}
