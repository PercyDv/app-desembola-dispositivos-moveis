package com.gestao.desembola.model;

import java.math.BigDecimal;

public class Lancamento {

    private final OrigemLancamento origem;
    private final String id;
    private final String descricao;
    private final BigDecimal valor;
    private final String detalhe;
    private final long qtdComprovantes;

    public Lancamento(OrigemLancamento origem, String id, String descricao,
                      BigDecimal valor, String detalhe, long qtdComprovantes) {
        this.origem = origem;
        this.id = id;
        this.descricao = descricao;
        this.valor = valor;
        this.detalhe = detalhe;
        this.qtdComprovantes = qtdComprovantes;
    }

    public OrigemLancamento getOrigem() { return origem; }

    public String getId() { return id; }

    public String getDescricao() { return descricao; }

    public BigDecimal getValor() { return valor; }

    public String getDetalhe() { return detalhe; }

    public long getQtdComprovantes() { return qtdComprovantes; }

    public boolean isEntrada() { return origem.isEntrada(); }
}
