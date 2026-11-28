package com.gestao.desembola.model;

import java.math.BigDecimal;
import java.util.UUID;

public class SaldoExtra extends Saldo {

    private String idSaldoExtra;

    public SaldoExtra() {
        super();
        this.idSaldoExtra = UUID.randomUUID().toString();
    }

    public SaldoExtra(String descricao, BigDecimal valor, TipoClassificacao tipo) {
        super(descricao, valor, tipo);
        this.idSaldoExtra = UUID.randomUUID().toString();
    }

    public String getIdSaldoExtra()          { return idSaldoExtra; }

    public void setIdSaldoExtra(String id)   { this.idSaldoExtra = id; }
}
