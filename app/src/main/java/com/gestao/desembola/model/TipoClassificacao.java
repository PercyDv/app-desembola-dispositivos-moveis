package com.gestao.desembola.model;

public enum TipoClassificacao {
    FIXO("Fixo"),
    VARIAVEL("Variável");

    private final String descricao;

    TipoClassificacao(String descricao) { this.descricao = descricao; }

    public String getDescricao() { return descricao; }

    @Override
    public String toString() { return descricao; }
}
