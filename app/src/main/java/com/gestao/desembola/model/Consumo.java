package com.gestao.desembola.model;

import com.gestao.desembola.util.Datas;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Consumo {

    private String idConsumo;
    private String idUsuario;
    private String periodo;
    private List<Saldo> saldos = new ArrayList<>();
    private List<Gasto> gastos = new ArrayList<>();
    private List<SaldoExtra> saldosExtra = new ArrayList<>();

    public Consumo() { this.idConsumo = UUID.randomUUID().toString(); }

    public Consumo(String periodo) {
        this();
        this.periodo = periodo;
    }

    public BigDecimal getTotalSaldos() {
        BigDecimal total = BigDecimal.ZERO;
        for (Saldo s : saldos) total = total.add(s.getValor());
        return total;
    }

    public BigDecimal getTotalSaldoExtra() {
        BigDecimal total = BigDecimal.ZERO;
        for (SaldoExtra s : saldosExtra) total = total.add(s.getValor());
        return total;
    }

    public BigDecimal getReceitaTotal() { return getTotalSaldos().add(getTotalSaldoExtra()); }

    public BigDecimal getTotalGastos() {
        BigDecimal total = BigDecimal.ZERO;
        for (Gasto g : gastos) total = total.add(g.getValor());
        return total;
    }

    public BigDecimal getSaldoRestante() {
        return getReceitaTotal().subtract(getTotalGastos());
    }

    public String getId()             { return idConsumo; }

    public void setId(String id)      { this.idConsumo = id; }

    public String getIdUsuario()      { return idUsuario; }

    public void setIdUsuario(String id) { this.idUsuario = id; }

    public String getPeriodo()        { return periodo; }

    public String getPeriodoFormatado() { return Datas.formatarPeriodo(periodo); }

    public void setPeriodo(String p)  { this.periodo = p; }

    public List<Saldo> getSaldos()    { return saldos; }

    public void setSaldos(List<Saldo> s) { this.saldos = s; }

    public List<Gasto> getGastos()    { return gastos; }

    public void setGastos(List<Gasto> g) { this.gastos = g; }

    public List<SaldoExtra> getSaldosExtra() { return saldosExtra; }

    public void setSaldosExtra(List<SaldoExtra> r) { this.saldosExtra = r; }
}
