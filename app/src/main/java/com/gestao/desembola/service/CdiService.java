package com.gestao.desembola.service;

import android.content.Context;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.repository.ConsumoRepository;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public class CdiService {

    private static final BigDecimal CDI_ANUAL = new BigDecimal("0.105");
    private final ConsumoRepository repository;

    public CdiService(Context context) {
        this.repository = new ConsumoRepository(DatabaseHelper.getInstance(context));
    }

    public BigDecimal calcular(BigDecimal aporteMensal, BigDecimal percentualCdi, int meses) {

        BigDecimal taxaAnual = CDI_ANUAL
                .multiply(percentualCdi.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP));

        BigDecimal taxaMensal = taxaAnual.divide(new BigDecimal("12"), 10, RoundingMode.HALF_UP);

        MathContext mc = new MathContext(15, RoundingMode.HALF_UP);

        if (taxaMensal.compareTo(BigDecimal.ZERO) == 0) {
            return aporteMensal.multiply(new BigDecimal(meses)).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal fator = BigDecimal.ONE.add(taxaMensal).pow(meses, mc);
        BigDecimal numerador = fator.subtract(BigDecimal.ONE);
        BigDecimal montante = aporteMensal.multiply(numerador.divide(taxaMensal, 10, RoundingMode.HALF_UP));

        return montante.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularESalvar(String idUsuario, BigDecimal aporteMensal,
                                      BigDecimal percentualCdi, int meses) {
        BigDecimal resultado = calcular(aporteMensal, percentualCdi, meses);
        repository.registrarSimulacao(idUsuario, aporteMensal, percentualCdi, meses, resultado);
        return resultado;
    }
}
