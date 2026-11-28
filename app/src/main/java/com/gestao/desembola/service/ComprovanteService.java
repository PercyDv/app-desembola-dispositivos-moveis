package com.gestao.desembola.service;

import android.content.Context;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.Natureza;
import com.gestao.desembola.model.OrigemLancamento;
import com.gestao.desembola.repository.ComprovanteRepository;
import com.gestao.desembola.util.Arquivos;

import java.util.List;

public class ComprovanteService {

    private final ComprovanteRepository repository;

    public ComprovanteService(Context context) {
        this.repository = new ComprovanteRepository(DatabaseHelper.getInstance(context));
    }

    public long inserir(Comprovante comprovante) {                       // CREATE
        return repository.inserir(comprovante);
    }

    public List<Comprovante> listarDoLancamento(OrigemLancamento origem, String idLancamento) {
        return repository.listarPorLancamento(origem, idLancamento);
    }
    public List<Comprovante> listarDoUsuario(String idUsuario, Natureza filtro) {
        return repository.listarPorUsuario(idUsuario, filtro);
    }

    public long contarDoLancamento(OrigemLancamento origem, String idLancamento) {
        return repository.contarPorLancamento(origem, idLancamento);
    }

    public void atualizarDescricao(long id, String descricao) {
        repository.atualizarDescricao(id, descricao);
    }
    public void excluir(Comprovante comprovante) {
        repository.excluir(comprovante.getId());
        Arquivos.apagar(comprovante.getCaminho());
    }
    public void excluirDoLancamento(OrigemLancamento origem, String idLancamento) {
        for (Comprovante c : repository.listarPorLancamento(origem, idLancamento)) excluir(c);
    }
}
