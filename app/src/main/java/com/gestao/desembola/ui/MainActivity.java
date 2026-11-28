package com.gestao.desembola.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Categoria;
import com.gestao.desembola.model.Consumo;
import com.gestao.desembola.model.Lancamento;
import com.gestao.desembola.model.OrigemLancamento;
import com.gestao.desembola.model.SituacaoFinanceira;
import com.gestao.desembola.model.Usuario;
import com.gestao.desembola.service.CdiService;
import com.gestao.desembola.service.ConsumoService;
import com.gestao.desembola.service.UsuarioService;
import com.gestao.desembola.util.Datas;
import com.gestao.desembola.util.Moeda;
import com.gestao.desembola.util.Sessao;
import com.gestao.desembola.util.Telas;
import com.google.android.material.appbar.MaterialToolbar;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


public class MainActivity extends AppCompatActivity {

    private static final String ESTADO_PERIODO = "periodo";

    private ConsumoService consumoService;
    private CdiService cdiService;

    private String idUsuario;
    private String periodo;
    private Consumo consumoAtual;

    private final List<Lancamento> lancamentos = new ArrayList<>();
    private LancamentoAdapter adapter;

    private TextView txtPeriodo, txtReceita, txtGastos, txtRestante, txtPercentual;
    private ProgressBar barraConsumo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Usuario usuario = new UsuarioService(this).buscarPorId(Sessao.idUsuario(this));
        if (usuario == null) {
            sair();
            return;
        }
        idUsuario = usuario.getIdUsuario();

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setSubtitle("Olá, " + usuario.getNome());

        consumoService = new ConsumoService(this);
        cdiService = new CdiService(this);

        periodo = savedInstanceState != null
                ? savedInstanceState.getString(ESTADO_PERIODO, Datas.periodoAtual())
                : Datas.periodoAtual();

        txtPeriodo = findViewById(R.id.txtPeriodo);
        txtReceita = findViewById(R.id.txtReceita);
        txtGastos = findViewById(R.id.txtGastos);
        txtRestante = findViewById(R.id.txtRestante);
        txtPercentual = findViewById(R.id.txtPercentual);
        barraConsumo = findViewById(R.id.barraConsumo);

        ListView listView = findViewById(R.id.listaLancamentos);
        adapter = new LancamentoAdapter(this, lancamentos);
        listView.setAdapter(adapter);
        listView.setEmptyView(findViewById(R.id.txtVazio));

        findViewById(R.id.btnMesAnterior).setOnClickListener(v -> mudarMes(-1));
        findViewById(R.id.btnProximoMes).setOnClickListener(v -> mudarMes(1));

        Button btnEntrada = findViewById(R.id.btnEntrada);
        Button btnSaida = findViewById(R.id.btnSaida);
        btnEntrada.setOnClickListener(v -> escolherTipoEntrada());
        btnSaida.setOnClickListener(v -> abrirLancamento(OrigemLancamento.GASTO, null));


        listView.setOnItemClickListener((parent, view, position, id) -> {
            Lancamento l = lancamentos.get(position);
            abrirLancamento(l.getOrigem(), l.getId());
        });


        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            mostrarOpcoes(lancamentos.get(position));
            return true;
        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        if (idUsuario != null) carregarTela();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_PERIODO, periodo);
    }



    private void mudarMes(int meses) {
        periodo = Datas.somarMeses(periodo, meses);
        carregarTela();
    }

    private void carregarTela() {
        txtPeriodo.setText(Datas.formatarPeriodo(periodo));
        consumoAtual = consumoService.carregarCompleto(idUsuario, periodo);

        BigDecimal receita = BigDecimal.ZERO, gastos = BigDecimal.ZERO, restante = BigDecimal.ZERO;
        BigDecimal percentual = BigDecimal.ZERO;
        if (consumoAtual != null) {
            SituacaoFinanceira sf = consumoService.calcularSituacao(consumoAtual);
            receita = sf.getReceitaTotal();
            gastos = sf.getTotalGastos();
            restante = sf.getSaldoRestante();
            percentual = sf.getPercentualGasto();
        }
        txtReceita.setText(Moeda.formatar(receita));
        txtGastos.setText(Moeda.formatar(gastos));
        txtRestante.setText(Moeda.formatar(restante));
        txtRestante.setTextColor(ContextCompat.getColor(this,
                restante.signum() < 0 ? R.color.cor_saida : R.color.cor_entrada));
        barraConsumo.setProgress(Math.min(100, percentual.intValue()));
        txtPercentual.setText(Moeda.percentual(percentual) + " da receita consumido");

        lancamentos.clear();
        lancamentos.addAll(consumoService.listarLancamentos(consumoAtual));
        adapter.notifyDataSetChanged();
    }


    private void escolherTipoEntrada() {
        OrigemLancamento[] opcoes = {OrigemLancamento.SALDO, OrigemLancamento.SALDO_EXTRA};
        String[] nomes = {"Saldo (salário, renda principal)", "Saldo extra (freela, bônus, venda)"};
        new AlertDialog.Builder(this)
                .setTitle("Nova entrada")
                .setItems(nomes, (d, qual) -> abrirLancamento(opcoes[qual], null))
                .show();
    }

    private void abrirLancamento(OrigemLancamento origem, String id) {
        Intent intent = new Intent(this, LancamentoActivity.class);
        intent.putExtra(LancamentoActivity.EXTRA_ORIGEM, origem.name());
        intent.putExtra(LancamentoActivity.EXTRA_PERIODO, periodo);
        if (id != null) intent.putExtra(LancamentoActivity.EXTRA_ID, id);
        startActivity(intent);
    }


    private void mostrarOpcoes(Lancamento l) {
        String[] opcoes = {"Editar / ver comprovantes", "Excluir"};
        new AlertDialog.Builder(this)
                .setTitle(l.getDescricao())
                .setItems(opcoes, (d, qual) -> {
                    if (qual == 0) abrirLancamento(l.getOrigem(), l.getId());
                    else confirmarExclusao(l);
                })
                .show();
    }

    private void confirmarExclusao(Lancamento l) {
        String msg = "Excluir \"" + l.getDescricao() + "\"?";
        if (l.getQtdComprovantes() > 0)
            msg += "\n\nOs " + l.getQtdComprovantes() + " comprovante(s) anexado(s) também serão apagados.";
        new AlertDialog.Builder(this)
                .setTitle("Excluir lançamento")
                .setMessage(msg)
                .setPositiveButton("Excluir", (d, w) -> {
                    consumoService.removerLancamento(l.getOrigem(), l.getId());
                    carregarTela();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }



    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_comprovantes) {
            startActivity(new Intent(this, ComprovantesActivity.class));
        } else if (id == R.id.menu_mapa) {
            Intent mapa = new Intent(this, MapaActivity.class);
            mapa.putExtra(MapaActivity.EXTRA_PERIODO, periodo);
            startActivity(mapa);
        } else if (id == R.id.menu_cep) {
            startActivity(new Intent(this, CepActivity.class));
        } else if (id == R.id.menu_categorias) {
            mostrarGastosPorCategoria();
        } else if (id == R.id.menu_historico) {
            mostrarHistorico();
        } else if (id == R.id.menu_cdi) {
            simulacaoCdi();
        } else if (id == R.id.menu_sair) {
            Sessao.sair(this);
            sair();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void mostrarGastosPorCategoria() {
        if (consumoAtual == null || consumoAtual.getGastos().isEmpty()) {
            Toast.makeText(this, "Nenhum gasto em " + Datas.formatarPeriodo(periodo), Toast.LENGTH_SHORT).show();
            return;
        }
        SituacaoFinanceira sf = consumoService.calcularSituacao(consumoAtual);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Categoria, BigDecimal> e : sf.getGastosPorCategoria().entrySet()) {
            BigDecimal pct = sf.getPercentualPorCategoria().get(e.getKey());
            sb.append(e.getKey().getDescricao()).append(": ")
                    .append(Moeda.formatar(e.getValue()))
                    .append("  (").append(Moeda.percentual(pct)).append(")\n");
        }
        sb.append("\nSaldo principal: ").append(Moeda.formatar(sf.getTotalSaldos()))
                .append("\nSaldo extra: ").append(Moeda.formatar(sf.getTotalSaldoExtra()));

        new AlertDialog.Builder(this)
                .setTitle("Gastos por categoria — " + sf.getPeriodoFormatado())
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void mostrarHistorico() {
        List<Consumo> historico = consumoService.listarHistorico(idUsuario);
        if (historico.isEmpty()) {
            Toast.makeText(this, "Nenhum registro encontrado.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] linhas = new String[historico.size()];
        for (int i = 0; i < historico.size(); i++) {
            Consumo c = historico.get(i);
            linhas[i] = c.getPeriodoFormatado()
                    + "\n  Receita " + Moeda.formatar(c.getReceitaTotal())
                    + "  •  Gastos " + Moeda.formatar(c.getTotalGastos())
                    + "\n  Restante " + Moeda.formatar(c.getSaldoRestante());
        }
        new AlertDialog.Builder(this)
                .setTitle("Histórico (toque para abrir o mês)")
                .setItems(linhas, (d, qual) -> {
                    periodo = historico.get(qual).getPeriodo();
                    carregarTela();
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void simulacaoCdi() {
        View form = getLayoutInflater().inflate(R.layout.dialog_cdi, null);
        EditText edtAporte = form.findViewById(R.id.edtAporte);
        EditText edtPercentual = form.findViewById(R.id.edtPercentual);
        EditText edtMeses = form.findViewById(R.id.edtMeses);

        new AlertDialog.Builder(this)
                .setTitle("Simulação CDI")
                .setView(form)
                .setPositiveButton("Simular", (d, w) -> {
                    BigDecimal aporte = Moeda.ler(edtAporte.getText().toString());
                    BigDecimal percentual = Moeda.ler(edtPercentual.getText().toString());
                    int meses;
                    try {
                        meses = Integer.parseInt(edtMeses.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        meses = 0;
                    }
                    if (aporte == null || percentual == null || meses <= 0) {
                        Toast.makeText(this, "Preencha os três campos com valores maiores que zero",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    BigDecimal resultado = cdiService.calcularESalvar(idUsuario, aporte, percentual, meses);
                    BigDecimal investido = aporte.multiply(new BigDecimal(meses));
                    mostrarResultadoCdi(aporte, percentual, meses, investido, resultado);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void mostrarResultadoCdi(BigDecimal aporte, BigDecimal percentual, int meses,
                                     BigDecimal investido, BigDecimal resultado) {
        String msg = "Aporte mensal: " + Moeda.formatar(aporte) +
                "\nCDI utilizado: " + Moeda.percentual(percentual) +
                "\nPeríodo: " + meses + " meses" +
                "\n\nTotal investido: " + Moeda.formatar(investido) +
                "\nRendimento bruto: " + Moeda.formatar(resultado.subtract(investido)) +
                "\nMontante final: " + Moeda.formatar(resultado);
        new AlertDialog.Builder(this)
                .setTitle("Resultado da simulação")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .show();
    }

    private void sair() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
