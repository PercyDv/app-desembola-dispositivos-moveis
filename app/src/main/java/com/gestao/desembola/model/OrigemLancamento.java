package com.gestao.desembola.model;

public enum OrigemLancamento {
    SALDO("Saldo", Natureza.ENTRADA),
    SALDO_EXTRA("Saldo extra", Natureza.ENTRADA),
    GASTO("Gasto", Natureza.SAIDA);

    private final String descricao;
    private final Natureza natureza;

    OrigemLancamento(String descricao, Natureza natureza) {
        this.descricao = descricao;
        this.natureza = natureza;
    }

    public String getDescricao() { return descricao; }

    public Natureza getNatureza() { return natureza; }

    public boolean isEntrada() { return natureza == Natureza.ENTRADA; }

    @Override
    public String toString() { return descricao; }
}
