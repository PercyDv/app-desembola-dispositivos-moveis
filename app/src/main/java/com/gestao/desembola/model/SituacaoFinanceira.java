package com.gestao.desembola.model;

import com.gestao.desembola.util.Datas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public class SituacaoFinanceira {

    private String periodo;
    private BigDecimal totalSaldos;
    private BigDecimal totalSaldoExtra;
    private BigDecimal receitaTotal;
    private BigDecimal totalGastos;
    private BigDecimal saldoRestante;
    private Map<Categoria, BigDecimal> gastosPorCategoria;
    private Map<Categoria, BigDecimal> percentualPorCategoria;

    public BigDecimal getPercentualGasto() {
        if (receitaTotal == null || receitaTotal.compareTo(BigDecimal.ZERO) == 0)
            return BigDecimal.ZERO;
        return totalGastos
                .multiply(new BigDecimal("100"))
                .divide(receitaTotal, 2, RoundingMode.HALF_UP);
    }

    public String getPeriodoFormatado() { return Datas.formatarPeriodo(periodo); }

    public void setPeriodo(String periodo) { this.periodo = periodo; }

    public BigDecimal getTotalSaldos() { return totalSaldos; }

    public void setTotalSaldos(BigDecimal totalSaldos) { this.totalSaldos = totalSaldos; }

    public BigDecimal getTotalSaldoExtra() { return totalSaldoExtra; }

    public void setTotalSaldoExtra(BigDecimal totalSaldoExtra) { this.totalSaldoExtra = totalSaldoExtra; }

    public BigDecimal getReceitaTotal() { return receitaTotal; }

    public void setReceitaTotal(BigDecimal receitaTotal) { this.receitaTotal = receitaTotal; }

    public BigDecimal getTotalGastos() { return totalGastos; }

    public void setTotalGastos(BigDecimal totalGastos) { this.totalGastos = totalGastos; }

    public BigDecimal getSaldoRestante() { return saldoRestante; }

    public void setSaldoRestante(BigDecimal saldoRestante) { this.saldoRestante = saldoRestante; }

    public Map<Categoria, BigDecimal> getGastosPorCategoria() { return gastosPorCategoria; }

    public void setGastosPorCategoria(Map<Categoria, BigDecimal> g) { this.gastosPorCategoria = g; }

    public Map<Categoria, BigDecimal> getPercentualPorCategoria() { return percentualPorCategoria; }

    public void setPercentualPorCategoria(Map<Categoria, BigDecimal> p) { this.percentualPorCategoria = p; }
}
