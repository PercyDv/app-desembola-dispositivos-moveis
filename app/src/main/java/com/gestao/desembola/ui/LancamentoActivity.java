package com.gestao.desembola.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Categoria;
import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.Consumo;
import com.gestao.desembola.model.Gasto;
import com.gestao.desembola.model.OrigemLancamento;
import com.gestao.desembola.model.Saldo;
import com.gestao.desembola.model.SaldoExtra;
import com.gestao.desembola.model.TipoClassificacao;
import com.gestao.desembola.service.ComprovanteService;
import com.gestao.desembola.service.ConsumoService;
import com.gestao.desembola.util.Arquivos;
import com.gestao.desembola.util.Datas;
import com.gestao.desembola.util.Moeda;
import com.gestao.desembola.util.Sessao;
import com.gestao.desembola.util.Telas;
import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class LancamentoActivity extends AppCompatActivity {

    public static final String EXTRA_ORIGEM = "origem";
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_PERIODO = "periodo";

    private static final String ESTADO_ID = "idLancamento";
    private static final String ESTADO_DATA = "dataGasto";
    private static final String ESTADO_CAMINHO = "caminhoAtual";
    private static final String ESTADO_TIPO = "tipoAtual";
    private static final String ESTADO_TIPO_PENDENTE = "tipoPendente";

    private ConsumoService consumoService;
    private ComprovanteService comprovanteService;

    private String idUsuario;
    private OrigemLancamento origem;
    private String periodo;
    private String idLancamento;
    private String dataGasto;

    private EditText edtDescricao, edtValor;
    private Spinner spnTipo, spnCategoria;
    private Button btnData;
    private MaterialToolbar toolbar;
    private LinearLayout containerComprovantes;
    private TextView txtSemComprovantes, txtTituloComprovantes, txtStatusCamera;

    private final List<Comprovante> comprovantes = new ArrayList<>();
    private ComprovanteAdapter comprovanteAdapter;

    private LocalGastoFormulario localForm;   // local do gasto (opcional, só para GASTO)

    private File arquivoAtual;
    private String tipoAtual;
    private String tipoPendente;

    private final ActivityResultLauncher<String> pedirPermissaoLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> {
                atualizarStatusCamera();
                if (concedida) {
                    if (tipoPendente != null) abrirCamera(tipoPendente);
                } else if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                    mostrarDialogoConfiguracoes();
                } else {
                    Toast.makeText(this, R.string.permissao_sem_camera, Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> tirarFotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(),
                    sucesso -> tratarResultadoCaptura(Boolean.TRUE.equals(sucesso)));

    private final ActivityResultLauncher<Uri> gravarVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.CaptureVideo(),
                    sucesso -> tratarResultadoCaptura(Boolean.TRUE.equals(sucesso)));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_lancamento);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        consumoService = new ConsumoService(this);
        comprovanteService = new ComprovanteService(this);
        idUsuario = Sessao.idUsuario(this);

        origem = OrigemLancamento.valueOf(getIntent().getStringExtra(EXTRA_ORIGEM));
        periodo = getIntent().getStringExtra(EXTRA_PERIODO);
        if (periodo == null) periodo = Datas.periodoAtual();
        idLancamento = getIntent().getStringExtra(EXTRA_ID);
        dataGasto = Datas.dataPadraoDoPeriodo(periodo);

        if (savedInstanceState != null) {
            idLancamento = savedInstanceState.getString(ESTADO_ID, idLancamento);
            dataGasto = savedInstanceState.getString(ESTADO_DATA, dataGasto);
            String caminho = savedInstanceState.getString(ESTADO_CAMINHO);
            if (caminho != null) arquivoAtual = new File(caminho);
            tipoAtual = savedInstanceState.getString(ESTADO_TIPO);
            tipoPendente = savedInstanceState.getString(ESTADO_TIPO_PENDENTE);
        }

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        edtDescricao = findViewById(R.id.edtDescricao);
        edtValor = findViewById(R.id.edtValor);
        spnTipo = findViewById(R.id.spnTipo);
        spnCategoria = findViewById(R.id.spnCategoria);
        btnData = findViewById(R.id.btnData);
        containerComprovantes = findViewById(R.id.containerComprovantes);
        txtSemComprovantes = findViewById(R.id.txtSemComprovantes);
        txtTituloComprovantes = findViewById(R.id.txtTituloComprovantes);
        txtStatusCamera = findViewById(R.id.txtStatusCamera);

        spnTipo.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, TipoClassificacao.values()));
        spnCategoria.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Categoria.values()));

        boolean gasto = origem == OrigemLancamento.GASTO;
        findViewById(R.id.grupoGasto).setVisibility(gasto ? View.VISIBLE : View.GONE);
        if (gasto) spnTipo.setSelection(TipoClassificacao.VARIAVEL.ordinal());
        edtDescricao.setHint(gasto ? "Descrição (ex.: Mercado)" : "Descrição (ex.: Salário)");
        btnData.setOnClickListener(v -> escolherData());

        Button btnFoto = findViewById(R.id.btnFoto);
        btnFoto.setText(origem.isEntrada() ? "Foto do comprovante de entrada" : "Foto do comprovante de saída");
        btnFoto.setOnClickListener(v -> iniciarCaptura(Comprovante.TIPO_FOTO));
        findViewById(R.id.btnVideo).setOnClickListener(v -> iniciarCaptura(Comprovante.TIPO_VIDEO));
        findViewById(R.id.btnSalvar).setOnClickListener(v -> {
            if (salvarLancamento()) finish();
        });

        comprovanteAdapter = new ComprovanteAdapter(this, comprovantes);

        if (gasto) {
            localForm = new LocalGastoFormulario(this, findViewById(R.id.grupoLocal));
            localForm.restaurar(savedInstanceState, idLancamento);
        }

        if (idLancamento != null && savedInstanceState == null) preencherCampos();

        atualizarTitulo();
        atualizarBotaoData();
        carregarComprovantes();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_ID, idLancamento);
        outState.putString(ESTADO_DATA, dataGasto);
        if (arquivoAtual != null) outState.putString(ESTADO_CAMINHO, arquivoAtual.getAbsolutePath());
        outState.putString(ESTADO_TIPO, tipoAtual);
        outState.putString(ESTADO_TIPO_PENDENTE, tipoPendente);
        if (localForm != null) localForm.guardarEstado(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarStatusCamera();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (localForm != null) localForm.liberar();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void atualizarTitulo() {
        String acao = idLancamento == null ? "Nova " : "Editar ";
        toolbar.setTitle(acao + (origem.isEntrada() ? "entrada" : "saída"));
        boolean mostrarMes = idLancamento == null && origem != OrigemLancamento.GASTO;
        toolbar.setSubtitle(origem.getDescricao() + (mostrarMes ? " • " + Datas.formatarPeriodo(periodo) : ""));
    }

    private void preencherCampos() {
        switch (origem) {
            case SALDO: {
                Saldo s = consumoService.buscarSaldo(idLancamento);
                if (s == null) { naoEncontrado(); return; }
                preencherComuns(s.getDescricao(), s.getValor(), s.getTipo());
                break;
            }
            case SALDO_EXTRA: {
                SaldoExtra s = consumoService.buscarSaldoExtra(idLancamento);
                if (s == null) { naoEncontrado(); return; }
                preencherComuns(s.getDescricao(), s.getValor(), s.getTipo());
                break;
            }
            case GASTO: {
                Gasto g = consumoService.buscarGasto(idLancamento);
                if (g == null) { naoEncontrado(); return; }
                preencherComuns(g.getDescricao(), g.getValor(), g.getTipo());
                spnCategoria.setSelection(g.getCategoria().ordinal());
                dataGasto = g.getData();
                break;
            }
        }
    }

    private void preencherComuns(String descricao, BigDecimal valor, TipoClassificacao tipo) {
        edtDescricao.setText(descricao);
        edtValor.setText(Moeda.paraCampo(valor));
        spnTipo.setSelection(tipo.ordinal());
    }

    private void naoEncontrado() {
        Toast.makeText(this, "Lançamento não encontrado", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void escolherData() {
        int[] p = Datas.partes(dataGasto);
        new DatePickerDialog(this, (picker, ano, mes, dia) -> {
            dataGasto = Datas.isoDe(ano, mes, dia);
            atualizarBotaoData();
        }, p[0], p[1], p[2]).show();
    }

    private void atualizarBotaoData() {
        btnData.setText(Datas.isoParaBr(dataGasto));
    }

    private boolean salvarLancamento() {
        String descricao = edtDescricao.getText().toString().trim();
        BigDecimal valor = Moeda.ler(edtValor.getText().toString());
        if (descricao.isEmpty()) {
            edtDescricao.setError("Campo obrigatório");
            edtDescricao.requestFocus();
            return false;
        }
        if (valor == null) {
            edtValor.setError("Valor inválido! Use 1500,00 (maior que zero)");
            edtValor.requestFocus();
            return false;
        }
        TipoClassificacao tipo = (TipoClassificacao) spnTipo.getSelectedItem();
        boolean novo = idLancamento == null;

        switch (origem) {
            case SALDO: {
                if (novo) {
                    Consumo consumo = consumoService.buscarOuCriar(idUsuario, periodo);
                    Saldo s = new Saldo(descricao, valor, tipo);
                    consumoService.adicionarSaldo(consumo, s);
                    idLancamento = s.getIdSaldo();
                } else {
                    Saldo s = consumoService.buscarSaldo(idLancamento);
                    if (s == null) { naoEncontrado(); return false; }
                    s.setDescricao(descricao); s.setValor(valor); s.setTipo(tipo);
                    consumoService.atualizarSaldo(s);
                }
                break;
            }
            case SALDO_EXTRA: {
                if (novo) {
                    Consumo consumo = consumoService.buscarOuCriar(idUsuario, periodo);
                    SaldoExtra s = new SaldoExtra(descricao, valor, tipo);
                    consumoService.adicionarSaldoExtra(consumo, s);
                    idLancamento = s.getIdSaldoExtra();
                } else {
                    SaldoExtra s = consumoService.buscarSaldoExtra(idLancamento);
                    if (s == null) { naoEncontrado(); return false; }
                    s.setDescricao(descricao); s.setValor(valor); s.setTipo(tipo);
                    consumoService.atualizarSaldoExtra(s);
                }
                break;
            }
            case GASTO: {
                Categoria categoria = (Categoria) spnCategoria.getSelectedItem();
                if (novo) {
                    Gasto g = new Gasto(descricao, valor, dataGasto, categoria, tipo);
                    consumoService.adicionarGasto(idUsuario, g);
                    idLancamento = g.getIdGasto();
                } else {
                    Gasto g = consumoService.buscarGasto(idLancamento);
                    if (g == null) { naoEncontrado(); return false; }
                    g.setDescricao(descricao); g.setValor(valor); g.setTipo(tipo);
                    g.setCategoria(categoria); g.setData(dataGasto);
                    consumoService.atualizarGasto(idUsuario, g);
                }
                break;
            }
        }

        if (origem == OrigemLancamento.GASTO && localForm != null) {
            localForm.salvar(idLancamento);   // depois do gasto salvo; falha aqui não o derruba
        }

        if (novo) {
            String sinal = origem.isEntrada() ? "Entrada" : "Saída";
            Toast.makeText(this, sinal + " de " + Moeda.formatar(valor) + " registrada!", Toast.LENGTH_SHORT).show();
            atualizarTitulo();
        }
        return true;
    }

    private void iniciarCaptura(String tipo) {
        if (!salvarLancamento()) return;
        tipoPendente = tipo;
        verificarPermissao();
    }

    private void verificarPermissao() {
        if (temPermissaoCamera()) {
            abrirCamera(tipoPendente);
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            mostrarExplicacao();
        } else {
            pedirPermissaoLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private boolean temPermissaoCamera() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void atualizarStatusCamera() {
        boolean concedida = temPermissaoCamera();
        txtStatusCamera.setText(concedida ? R.string.status_camera_concedida : R.string.status_camera_negada);
        txtStatusCamera.setTextColor(ContextCompat.getColor(this,
                concedida ? R.color.cor_entrada : R.color.cor_saida));
    }

    private void mostrarExplicacao() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.permissao_titulo_explicacao)
                .setMessage(R.string.permissao_msg_explicacao)
                .setPositiveButton(R.string.permissao_continuar, (dialogo, botao) ->
                        pedirPermissaoLauncher.launch(Manifest.permission.CAMERA))
                .setNegativeButton(R.string.permissao_agora_nao, null)
                .show();
    }

    private void mostrarDialogoConfiguracoes() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.permissao_titulo_negada)
                .setMessage(R.string.permissao_msg_negada)
                .setPositiveButton(R.string.permissao_abrir_configuracoes, (dialogo, botao) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.fromParts("package", getPackageName(), null));
                    startActivity(intent);
                })
                .setNegativeButton(R.string.permissao_cancelar, null)
                .show();
    }

    private void abrirCamera(String tipo) {
        tipoPendente = null;
        if (!temPermissaoCamera()) {
            atualizarStatusCamera();
            return;
        }
        try {
            tipoAtual = tipo;
            arquivoAtual = Arquivos.criarArquivo(this, tipo, origem);
            Uri uri = Arquivos.obterUri(this, arquivoAtual);

            if (Comprovante.TIPO_FOTO.equals(tipo)) {
                tirarFotoLauncher.launch(uri);
            } else {
                gravarVideoLauncher.launch(uri);
            }
        } catch (ActivityNotFoundException e) {
            arquivoAtual = null;
            Toast.makeText(this, "Nenhum app de câmera encontrado", Toast.LENGTH_LONG).show();
        }
    }

    private void tratarResultadoCaptura(boolean sucesso) {
        if (arquivoAtual == null) return;

        if (sucesso && arquivoAtual.exists() && arquivoAtual.length() > 0) {
            pedirDescricaoESalvar(arquivoAtual, tipoAtual);
        } else {
            Arquivos.apagar(arquivoAtual.getAbsolutePath());
            Toast.makeText(this, "Captura cancelada", Toast.LENGTH_SHORT).show();
        }
        arquivoAtual = null;
    }

    private void pedirDescricaoESalvar(File arquivo, String tipo) {
        EditText campo = new EditText(this);
        campo.setHint(origem.isEntrada() ? "Ex.: Comprovante PIX do salário" : "Ex.: Nota fiscal do mercado");
        campo.setText(edtDescricao.getText().toString().trim());
        campo.selectAll();

        new AlertDialog.Builder(this)
                .setTitle("Descrição do " + (Comprovante.TIPO_FOTO.equals(tipo) ? "comprovante" : "vídeo"))
                .setView(campo)
                .setCancelable(false)
                .setPositiveButton("Salvar", (d, w) -> {
                    Comprovante comp = new Comprovante(idUsuario, tipo, origem, idLancamento,
                            arquivo.getAbsolutePath(), campo.getText().toString().trim(), Datas.agoraBr());
                    long id = comprovanteService.inserir(comp);
                    if (id != -1) {
                        Toast.makeText(this, "Comprovante salvo com id " + id, Toast.LENGTH_SHORT).show();
                    }
                    carregarComprovantes();
                })
                .show();
    }

    private void carregarComprovantes() {
        comprovantes.clear();
        if (idLancamento != null) {
            comprovantes.addAll(comprovanteService.listarDoLancamento(origem, idLancamento));
        }
        txtTituloComprovantes.setText(getString(R.string.comprovantes) + " (" + comprovantes.size() + ")");

        containerComprovantes.removeAllViews();
        for (int i = 0; i < comprovantes.size(); i++) {
            Comprovante comp = comprovantes.get(i);
            View linha = comprovanteAdapter.getView(i, null, containerComprovantes);
            linha.setOnClickListener(v -> Arquivos.abrir(this, comp));
            linha.setOnLongClickListener(v -> {
                mostrarOpcoes(comp);
                return true;
            });
            containerComprovantes.addView(linha);
        }
        txtSemComprovantes.setVisibility(comprovantes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void mostrarOpcoes(Comprovante comp) {
        String[] opcoes = {"Editar descrição", "Excluir"};
        new AlertDialog.Builder(this)
                .setTitle("O que deseja fazer?")
                .setItems(opcoes, (d, qual) -> {
                    if (qual == 0) editarDescricao(comp);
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
                    carregarComprovantes();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmarExclusao(Comprovante comp) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir")
                .setMessage("Excluir este comprovante e o arquivo?")
                .setPositiveButton("Excluir", (d, w) -> {
                    comprovanteService.excluir(comp);
                    carregarComprovantes();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
