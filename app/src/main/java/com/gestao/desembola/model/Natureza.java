package com.gestao.desembola.model;

public enum Natureza {
    ENTRADA("Entrada"),
    SAIDA("Saída");

    private final String descricao;

    Natureza(String descricao) { this.descricao = descricao; }

    public String getDescricao() { return descricao; }

    @Override
    public String toString() { return descricao; }
}
