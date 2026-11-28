package com.gestao.desembola.service;

import android.content.Context;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Categoria;
import com.gestao.desembola.model.Consumo;
import com.gestao.desembola.model.Gasto;
import com.gestao.desembola.model.Lancamento;
import com.gestao.desembola.model.OrigemLancamento;
import com.gestao.desembola.model.Saldo;
import com.gestao.desembola.model.SaldoExtra;
import com.gestao.desembola.model.SituacaoFinanceira;
import com.gestao.desembola.repository.ComprovanteRepository;
import com.gestao.desembola.repository.ConsumoRepository;
import com.gestao.desembola.util.Datas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ConsumoService {

    private final ConsumoRepository repository;
    private final ComprovanteRepository comprovanteRepository;
    private final ComprovanteService comprovanteService;

    public ConsumoService(Context context) {
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        this.repository = new ConsumoRepository(helper);
        this.comprovanteRepository = new ComprovanteRepository(helper);
        this.comprovanteService = new ComprovanteService(context);
    }

    public Consumo buscarOuCriar(String idUsuario, String periodo) {
        Consumo existente = carregarCompleto(idUsuario, periodo);
        if (existente != null) return existente;

        Consumo novo = new Consumo(periodo);
        novo.setIdUsuario(idUsuario);
        return repository.salvar(novo);
    }
    public Consumo carregarCompleto(String idUsuario, String periodo) {
        Consumo c = repository.buscarPorPeriodo(idUsuario, periodo);
        if (c == null) return null;
        carregarFilhos(c);
        return c;
    }

    public List<Consumo> listarHistorico(String idUsuario) {
        List<Consumo> consumos = repository.listarPorUsuario(idUsuario);
        for (Consumo c : consumos) carregarFilhos(c);
        return consumos;
    }

    private void carregarFilhos(Consumo c) {
        c.setSaldos(repository.listarSaldos(c.getId()));
        c.setGastos(repository.listarGastos(c.getId()));
        c.setSaldosExtra(repository.listarSaldosExtra(c.getId()));
    }

    public void adicionarSaldo(Consumo consumo, Saldo saldo) {
        saldo.setIdConsumo(consumo.getId());
        repository.salvarSaldo(saldo);
    }

    public void adicionarSaldoExtra(Consumo consumo, SaldoExtra saldoExtra) {
        saldoExtra.setIdConsumo(consumo.getId());
        repository.salvarSaldoExtra(saldoExtra);
    }
    public void adicionarGasto(String idUsuario, Gasto gasto) {
        Consumo consumo = buscarOuCriar(idUsuario, Datas.periodoDaData(gasto.getData()));
        gasto.setIdConsumo(consumo.getId());
        repository.salvarGasto(gasto);
    }

    public Saldo buscarSaldo(String id) { return repository.buscarSaldo(id); }

    public SaldoExtra buscarSaldoExtra(String id) { return repository.buscarSaldoExtra(id); }

    public Gasto buscarGasto(String id) { return repository.buscarGasto(id); }

    public void atualizarSaldo(Saldo saldo) { repository.atualizarSaldo(saldo); }

    public void atualizarSaldoExtra(SaldoExtra saldoExtra) { repository.atualizarSaldoExtra(saldoExtra); }

    public void atualizarGasto(String idUsuario, Gasto gasto) {
        Consumo consumo = buscarOuCriar(idUsuario, Datas.periodoDaData(gasto.getData()));
        gasto.setIdConsumo(consumo.getId());
        repository.atualizarGasto(gasto);
    }

    public void removerLancamento(OrigemLancamento origem, String id) {
        comprovanteService.excluirDoLancamento(origem, id);
        switch (origem) {
            case SALDO:       repository.removerSaldo(id); break;
            case SALDO_EXTRA: repository.removerSaldoExtra(id); break;
            case GASTO:       repository.removerGasto(id); break;
        }
    }

    public List<Lancamento> listarLancamentos(Consumo consumo) {
        List<Lancamento> lista = new ArrayList<>();
        if (consumo == null) return lista;

        for (Saldo s : consumo.getSaldos()) {
            lista.add(new Lancamento(OrigemLancamento.SALDO, s.getIdSaldo(), s.getDescricao(), s.getValor(),
                    "Saldo • " + s.getTipo(),
                    comprovanteRepository.contarPorLancamento(OrigemLancamento.SALDO, s.getIdSaldo())));
        }
        for (SaldoExtra s : consumo.getSaldosExtra()) {
            lista.add(new Lancamento(OrigemLancamento.SALDO_EXTRA, s.getIdSaldoExtra(), s.getDescricao(), s.getValor(),
                    "Saldo extra • " + s.getTipo(),
                    comprovanteRepository.contarPorLancamento(OrigemLancamento.SALDO_EXTRA, s.getIdSaldoExtra())));
        }
        for (Gasto g : consumo.getGastos()) {
            lista.add(new Lancamento(OrigemLancamento.GASTO, g.getIdGasto(), g.getDescricao(), g.getValor(),
                    Datas.isoParaBr(g.getData()) + " • " + g.getCategoria() + " • " + g.getTipo(),
                    comprovanteRepository.contarPorLancamento(OrigemLancamento.GASTO, g.getIdGasto())));
        }
        return lista;
    }

    public SituacaoFinanceira calcularSituacao(Consumo consumo) {
        SituacaoFinanceira sf = new SituacaoFinanceira();
        sf.setPeriodo(consumo.getPeriodo());
        sf.setReceitaTotal(consumo.getReceitaTotal());
        sf.setTotalGastos(consumo.getTotalGastos());
        sf.setTotalSaldos(consumo.getTotalSaldos());
        sf.setTotalSaldoExtra(consumo.getTotalSaldoExtra());
        sf.setSaldoRestante(consumo.getSaldoRestante());

        Map<Categoria, BigDecimal> porCategoria = new EnumMap<>(Categoria.class);
        for (Gasto g : consumo.getGastos()) {
            BigDecimal atual = porCategoria.get(g.getCategoria());
            porCategoria.put(g.getCategoria(), atual == null ? g.getValor() : atual.add(g.getValor()));
        }
        sf.setGastosPorCategoria(porCategoria);

        Map<Categoria, BigDecimal> percentuais = new EnumMap<>(Categoria.class);
        BigDecimal total = consumo.getTotalGastos();
        if (total.compareTo(BigDecimal.ZERO) > 0) {
            for (Map.Entry<Categoria, BigDecimal> e : porCategoria.entrySet()) {
                percentuais.put(e.getKey(), e.getValue().multiply(new BigDecimal("100"))
                        .divide(total, 2, RoundingMode.HALF_UP));
            }
        }
        sf.setPercentualPorCategoria(percentuais);

        return sf;
    }
}
