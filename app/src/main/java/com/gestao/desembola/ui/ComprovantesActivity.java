package com.gestao.desembola.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ListView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.Natureza;
import com.gestao.desembola.service.ComprovanteService;
import com.gestao.desembola.util.Arquivos;
import com.gestao.desembola.util.Sessao;
import com.gestao.desembola.util.Telas;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.List;

public class ComprovantesActivity extends AppCompatActivity {

    private ComprovanteService comprovanteService;
    private String idUsuario;
    private Natureza filtro = null;

    private final List<Comprovante> comprovantes = new ArrayList<>();
    private ComprovanteAdapter adapter;
    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_comprovantes);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        comprovanteService = new ComprovanteService(this);
        idUsuario = Sessao.idUsuario(this);

        ListView listView = findViewById(R.id.listaComprovantes);
        adapter = new ComprovanteAdapter(this, comprovantes);
        listView.setAdapter(adapter);
        listView.setEmptyView(findViewById(R.id.txtVazio));

        MaterialButtonToggleGroup grupo = findViewById(R.id.grupoFiltro);
        grupo.addOnButtonCheckedListener((g, idBotao, marcado) -> {
            if (!marcado) return;
            if (idBotao == R.id.btnFiltroEntradas) filtro = Natureza.ENTRADA;
            else if (idBotao == R.id.btnFiltroSaidas) filtro = Natureza.SAIDA;
            else filtro = null;
            carregarLista();
        });

        listView.setOnItemClickListener((parent, view, position, id) ->
                Arquivos.abrir(this, comprovantes.get(position)));

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            mostrarOpcoes(comprovantes.get(position));
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarLista();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void carregarLista() {
        comprovantes.clear();
        comprovantes.addAll(comprovanteService.listarDoUsuario(idUsuario, filtro));
        adapter.notifyDataSetChanged();
        toolbar.setTitle(getString(R.string.comprovantes) + " (" + comprovantes.size() + ")");
    }

    private void mostrarOpcoes(Comprovante comp) {
        String[] opcoes = {"Editar descrição", "Ver lançamento", "Excluir"};
        new AlertDialog.Builder(this)
                .setTitle("O que deseja fazer?")
                .setItems(opcoes, (d, qual) -> {
                    if (qual == 0) editarDescricao(comp);
                    else if (qual == 1) abrirLancamento(comp);
                    else confirmarExclusao(comp);
                })
                .show();
    }

    private void editarDescricao(Comprovante comp) {
        EditText campo = new EditText(this);
        campo.setText(comp.getDescricao());
        new AlertDialog.Builder(this)
                .setTitle("Editar descrição")
                .setView(campo)
                .setPositiveButton("Salvar", (d, w) -> {
                    comprovanteService.atualizarDescricao(comp.getId(), campo.getText().toString().trim());
                    carregarLista();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirLancamento(Comprovante comp) {
        Intent intent = new Intent(this, LancamentoActivity.class);
        intent.putExtra(LancamentoActivity.EXTRA_ORIGEM, comp.getOrigem().name());
        intent.putExtra(LancamentoActivity.EXTRA_ID, comp.getIdLancamento());
        startActivity(intent);
    }

    private void confirmarExclusao(Comprovante comp) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir")
                .setMessage("Excluir este comprovante e o arquivo?")
                .setPositiveButton("Excluir", (d, w) -> {
                    comprovanteService.excluir(comp);
                    carregarLista();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
