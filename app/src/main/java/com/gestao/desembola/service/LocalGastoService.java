package com.gestao.desembola.service;

import android.content.Context;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.LocalGasto;
import com.gestao.desembola.model.PontoMapa;
import com.gestao.desembola.repository.LocalGastoRepository;
import com.gestao.desembola.util.Geo;

import java.util.List;

public class LocalGastoService {

    private final LocalGastoRepository repository;

    public LocalGastoService(Context context) {
        this.repository = new LocalGastoRepository(DatabaseHelper.getInstance(context));
    }

    /**
     * Grava o local do gasto. Se o formulário ficou vazio, remove o local que existia.
     * Coordenadas vão com 6 casas decimais (mais que isso é falsa precisão e dado pessoal demais).
     */
    public void salvar(String idGasto, LocalGasto local) {
        if (idGasto == null) return;
        if (local == null || !local.temConteudo()) {
            repository.remover(idGasto);
            return;
        }
        local.setIdGasto(idGasto);
        if (local.temCoordenadas()) {
            local.setCoordenadas(Geo.arredondar6(local.getLatitude()),
                    Geo.arredondar6(local.getLongitude()), local.getOrigemCoordenada());
        }
        repository.salvar(local);
    }

    public LocalGasto buscar(String idGasto) { return repository.buscar(idGasto); }

    public List<PontoMapa> listarPontos(String idUsuario, String periodo) {
        return repository.listarPontos(idUsuario, periodo);
    }

    public int contarGastos(String idUsuario, String periodo) {
        return repository.contarGastos(idUsuario, periodo);
    }
}
