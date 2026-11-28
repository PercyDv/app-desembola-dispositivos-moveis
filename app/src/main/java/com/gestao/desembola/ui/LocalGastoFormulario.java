package com.gestao.desembola.ui;

import android.Manifest;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Endereco;
import com.gestao.desembola.model.LocalGasto;
import com.gestao.desembola.service.GeocodificacaoService;
import com.gestao.desembola.service.LocalGastoService;
import com.gestao.desembola.service.NominatimService;
import com.gestao.desembola.service.RegistroAutomaticoLocal;
import com.gestao.desembola.service.ViaCepService;
import com.gestao.desembola.util.Localizacao;

import org.json.JSONException;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Seção opcional "Local do gasto" da tela de lançamento.
 * Dois caminhos chegam ao mesmo resultado (endereço + CEP + coordenadas):
 *   - CEP:  ViaCEP preenche o endereço; o Nominatim acha as coordenadas.
 *   - GPS:  posição -> Nominatim (reverse) -> endereço -> ViaCEP -> CEP.
 * Falhas aqui nunca impedem salvar o gasto: no máximo o local fica em branco.
 */
public class LocalGastoFormulario {

    private static final String ESTADO_LAT = "local_lat";
    private static final String ESTADO_LON = "local_lon";
    private static final String ESTADO_ORIGEM = "local_origem";
    private static final String ESTADO_AUTO = "local_auto_disparado";
    private static final float PRECISAO_RUIM_M = 100f;
    private static final int MAX_OPCOES_CEP = 15;

    private final AppCompatActivity activity;
    private final LocalGastoService service;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler tela = new Handler(Looper.getMainLooper());
    private boolean ativo = true;

    private final EditText edtCep, edtLogradouro, edtNumero, edtBairro, edtCidade, edtUf;
    private final TextView txtCoordenadas;
    private final ProgressBar progresso;
    private final Button btnBuscarCep, btnOndeEstou;
    private final CheckBox chkAuto;

    private boolean gastoNovo;               // tela aberta para um gasto novo
    private boolean autoDisparado;           // o registro automático já foi pedido
    private boolean pedindoPermissaoAuto;    // a permissão em andamento é a do checkbox

    private Double latitude, longitude;
    private String origemCoordenada;
    private Float precisaoM;       // só nesta sessão (não é gravada)

    private final ActivityResultLauncher<String[]> pedirPermissao;

    public LocalGastoFormulario(AppCompatActivity activity, View raiz) {
        this.activity = activity;
        this.service = new LocalGastoService(activity);

        edtCep = raiz.findViewById(R.id.edtLocalCep);
        edtLogradouro = raiz.findViewById(R.id.edtLocalLogradouro);
        edtNumero = raiz.findViewById(R.id.edtLocalNumero);
        edtBairro = raiz.findViewById(R.id.edtLocalBairro);
        edtCidade = raiz.findViewById(R.id.edtLocalCidade);
        edtUf = raiz.findViewById(R.id.edtLocalUf);
        txtCoordenadas = raiz.findViewById(R.id.txtLocalCoordenadas);
        progresso = raiz.findViewById(R.id.progressoLocal);
        btnBuscarCep = raiz.findViewById(R.id.btnBuscarCepLocal);
        btnOndeEstou = raiz.findViewById(R.id.btnOndeEstou);
        chkAuto = raiz.findViewById(R.id.chkLocalAuto);

        // precisa ser registrado antes de a Activity ficar visível (aqui: dentro do onCreate)
        pedirPermissao = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                    if (pedindoPermissaoAuto) {            // veio do checkbox: não lê a posição agora
                        pedindoPermissaoAuto = false;
                        if (!Localizacao.temPermissao(activity)) {
                            chkAuto.setChecked(false);
                            aviso(R.string.loc_sem_permissao);
                        }
                        return;
                    }
                    if (Localizacao.temPermissao(activity)) {
                        lerPosicao();
                    } else if (!ActivityCompat.shouldShowRequestPermissionRationale(
                            activity, Manifest.permission.ACCESS_FINE_LOCATION)
                            && !ActivityCompat.shouldShowRequestPermissionRationale(
                            activity, Manifest.permission.ACCESS_COARSE_LOCATION)) {
                        Localizacao.mostrarDialogoConfiguracoes(activity);   // negou "para sempre"
                    } else {
                        aviso(R.string.loc_sem_permissao);
                    }
                });

        // Já vem marcado se a permissão foi concedida antes; senão, marcar pede a permissão.
        chkAuto.setChecked(Localizacao.temPermissao(activity));
        chkAuto.setOnCheckedChangeListener((botao, marcado) -> {
            if (marcado && !Localizacao.temPermissao(activity)) {
                pedindoPermissaoAuto = true;
                Localizacao.mostrarExplicacao(activity,
                        () -> pedirPermissao.launch(Localizacao.PERMISSOES),
                        () -> {
                            pedindoPermissaoAuto = false;
                            chkAuto.setChecked(false);
                        });
            }
        });

        btnBuscarCep.setOnClickListener(v -> buscarPorCep());
        btnOndeEstou.setOnClickListener(v -> ondeEstou());
        raiz.findViewById(R.id.btnLimparLocal).setOnClickListener(v -> limpar());
        atualizarTextoCoordenadas();
    }

    // ------------------------------------------------------------ ciclo de vida

    /** Rotação de tela: restaura as coordenadas; senão, carrega o local já gravado do gasto. */
    public void restaurar(Bundle estado, String idGasto) {
        gastoNovo = (idGasto == null);
        if (estado != null) {
            if (estado.containsKey(ESTADO_LAT) && estado.containsKey(ESTADO_LON)) {
                latitude = estado.getDouble(ESTADO_LAT);
                longitude = estado.getDouble(ESTADO_LON);
                origemCoordenada = estado.getString(ESTADO_ORIGEM);
            }
            autoDisparado = estado.getBoolean(ESTADO_AUTO, false);
        } else if (idGasto != null) {
            carregar(service.buscar(idGasto));
        }
        atualizarTextoCoordenadas();
    }

    public void guardarEstado(Bundle saida) {
        saida.putBoolean(ESTADO_AUTO, autoDisparado);
        if (latitude != null && longitude != null) {
            saida.putDouble(ESTADO_LAT, latitude);
            saida.putDouble(ESTADO_LON, longitude);
            saida.putString(ESTADO_ORIGEM, origemCoordenada);
        }
    }

    public void liberar() {
        ativo = false;
        executor.shutdown();
    }

    /** Grava o local do gasto (ou remove, se a seção ficou vazia). Nunca derruba o fluxo. */
    public void salvar(String idGasto) {
        try {
            LocalGasto local = obter();
            if (!local.temConteudo()) {
                if (autoDisparado) return;          // não apagar o local registrado automaticamente
                if (gastoNovo && chkAuto.isChecked()) {
                    autoDisparado = true;           // gasto novo e seção vazia: registra a posição atual
                    RegistroAutomaticoLocal.registrar(activity, idGasto);
                    return;
                }
            }
            service.salvar(idGasto, local);
        } catch (RuntimeException e) {
            Toast.makeText(activity, R.string.local_erro_salvar, Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ caminho 1: CEP

    private void buscarPorCep() {
        String cep = texto(edtCep).replaceAll("[^0-9]", "");
        if (cep.length() != 8) {
            edtCep.setError("Digite um CEP com 8 números");
            return;
        }
        String numero = texto(edtNumero);
        ocupado(true);

        executor.execute(() -> {
            Endereco endereco = null;
            double[] coord = null;
            Integer aviso = null;
            String avisoTexto = null;
            try {
                endereco = ViaCepService.buscarEndereco(cep);
            } catch (ViaCepService.CepException e) {
                avisoTexto = e.getMessage();
            } catch (IOException e) {
                aviso = R.string.erro_conexao;
            } catch (JSONException e) {
                aviso = R.string.erro_resposta;
            }

            if (endereco != null) {
                try {
                    coord = GeocodificacaoService.coordenadasDe(endereco.getLogradouro(), numero,
                            endereco.getBairro(), endereco.getLocalidade(), endereco.getUf());
                    if (coord == null) aviso = R.string.local_sem_coordenadas_cep;
                } catch (IOException | JSONException e) {
                    aviso = R.string.local_falha_coordenadas;
                }
            }

            Endereco e = endereco;
            double[] c = coord;
            Integer a = aviso;
            String at = avisoTexto;
            tela.post(() -> {
                if (!ativo) return;
                ocupado(false);
                if (e != null) {
                    preencher(e);
                    if (c != null) definirCoordenadas(c[0], c[1], LocalGasto.ORIGEM_CEP, null);
                    else definirCoordenadas(null, null, null, null);
                }
                if (a != null) aviso(a);
                if (at != null) Toast.makeText(activity, at, Toast.LENGTH_LONG).show();
            });
        });
    }

    // ------------------------------------------------------------ caminho 2: GPS

    private void ondeEstou() {
        if (!Localizacao.temPermissao(activity)) {
            Localizacao.mostrarExplicacao(activity,
                    () -> pedirPermissao.launch(Localizacao.PERMISSOES),
                    () -> aviso(R.string.loc_sem_permissao));
            return;
        }
        lerPosicao();
    }

    private void lerPosicao() {
        ocupado(true);
        Localizacao.obterPosicaoAtual(activity, loc -> {
            if (!ativo) return;
            if (loc == null) {
                ocupado(false);
                aviso(R.string.loc_indisponivel);
                return;
            }
            double lat = loc.getLatitude();
            double lon = loc.getLongitude();
            Float precisao = loc.hasAccuracy() ? loc.getAccuracy() : null;

            executor.execute(() -> {
                GeocodificacaoService.Resultado r = null;
                try {
                    r = GeocodificacaoService.descobrirEndereco(lat, lon);
                } catch (IOException | JSONException ignorado) {
                    // sem internet ou resposta ruim: ainda guardamos as coordenadas do GPS
                }
                GeocodificacaoService.Resultado resultado = r;
                tela.post(() -> {
                    if (ativo) aplicarPosicao(lat, lon, precisao, resultado);
                });
            });
        });
    }

    private void aplicarPosicao(double lat, double lon, Float precisao,
                                GeocodificacaoService.Resultado r) {
        ocupado(false);
        // Grava as coordenadas do GPS (mais precisas que as do CEP); o CEP é só informação de endereço.
        definirCoordenadas(lat, lon, LocalGasto.ORIGEM_GPS, precisao);

        if (precisao != null && precisao > PRECISAO_RUIM_M) {
            Toast.makeText(activity, activity.getString(R.string.loc_precisao_ruim,
                    Math.round(precisao)), Toast.LENGTH_LONG).show();
        }
        if (r == null) {
            aviso(R.string.loc_sem_endereco);
            return;
        }
        if (r.osm == null) {
            aviso(R.string.loc_osm_desconhece);
            return;
        }

        preencherOsm(r.osm);
        List<Endereco> candidatos = r.candidatos;
        if (candidatos.size() == 1) {
            preencher(candidatos.get(0));
        } else if (candidatos.size() > 1) {
            escolherCep(candidatos);
        } else {
            aviso(R.string.loc_cep_nao_encontrado);
        }
    }

    /** Rua longa tem vários CEPs (faixas de numeração): quem escolhe é o usuário. */
    private void escolherCep(List<Endereco> candidatos) {
        int n = Math.min(candidatos.size(), MAX_OPCOES_CEP);
        String[] linhas = new String[n];
        for (int i = 0; i < n; i++) {
            Endereco e = candidatos.get(i);
            String complemento = e.getComplemento().isEmpty() ? "" : " • " + e.getComplemento();
            linhas[i] = e.getLogradouro() + " — " + e.getBairro() + "\nCEP " + e.getCep() + complemento;
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.loc_escolha_cep)
                .setItems(linhas, (d, qual) -> preencher(candidatos.get(qual)))
                .setNegativeButton(R.string.loc_nenhum, null)
                .show();
    }

    // ------------------------------------------------------------ campos

    private void preencher(Endereco e) {
        edtCep.setText(e.getCep().replaceAll("[^0-9]", ""));
        if (!e.getLogradouro().isEmpty()) edtLogradouro.setText(e.getLogradouro());
        if (!e.getBairro().isEmpty()) edtBairro.setText(e.getBairro());
        if (!e.getLocalidade().isEmpty()) edtCidade.setText(e.getLocalidade());
        if (!e.getUf().isEmpty()) edtUf.setText(e.getUf());
    }

    private void preencherOsm(NominatimService.EnderecoOsm e) {
        if (!e.logradouro.isEmpty()) edtLogradouro.setText(e.logradouro);
        if (!e.bairro.isEmpty()) edtBairro.setText(e.bairro);
        if (!e.localidade.isEmpty()) edtCidade.setText(e.localidade);
        if (!e.uf.isEmpty()) edtUf.setText(e.uf);
    }

    private void carregar(LocalGasto l) {
        if (l == null) return;
        edtCep.setText(l.getCep());
        edtLogradouro.setText(l.getLogradouro());
        edtNumero.setText(l.getNumero());
        edtBairro.setText(l.getBairro());
        edtCidade.setText(l.getLocalidade());
        edtUf.setText(l.getUf());
        latitude = l.getLatitude();
        longitude = l.getLongitude();
        origemCoordenada = l.getOrigemCoordenada();
    }

    private LocalGasto obter() {
        LocalGasto l = new LocalGasto();
        l.setCep(texto(edtCep).replaceAll("[^0-9]", ""));
        l.setLogradouro(texto(edtLogradouro));
        l.setNumero(texto(edtNumero));
        l.setBairro(texto(edtBairro));
        l.setLocalidade(texto(edtCidade));
        l.setUf(texto(edtUf).toUpperCase(Locale.ROOT));
        l.setCoordenadas(latitude, longitude, origemCoordenada);
        return l;
    }

    private void limpar() {
        for (EditText e : new EditText[]{edtCep, edtLogradouro, edtNumero, edtBairro, edtCidade, edtUf}) {
            e.setText("");
            e.setError(null);
        }
        definirCoordenadas(null, null, null, null);
    }

    private void definirCoordenadas(Double lat, Double lon, String origem, Float precisao) {
        latitude = lat;
        longitude = lon;
        origemCoordenada = origem;
        precisaoM = precisao;
        atualizarTextoCoordenadas();
    }

    private void atualizarTextoCoordenadas() {
        if (latitude == null || longitude == null) {
            txtCoordenadas.setText(R.string.local_sem_coordenadas);
            return;
        }
        String coords = String.format(Locale.US, "%.6f, %.6f", latitude, longitude);
        String origem;
        if (LocalGasto.ORIGEM_GPS.equals(origemCoordenada)) {
            origem = precisaoM != null
                    ? activity.getString(R.string.local_origem_gps_precisao, Math.round(precisaoM))
                    : activity.getString(R.string.local_origem_gps);
        } else {
            origem = activity.getString(R.string.local_origem_cep);
        }
        txtCoordenadas.setText(activity.getString(R.string.local_coordenadas, coords, origem));
    }

    // ------------------------------------------------------------ auxiliares

    private void ocupado(boolean ocupado) {
        progresso.setVisibility(ocupado ? View.VISIBLE : View.GONE);
        btnBuscarCep.setEnabled(!ocupado);
        btnOndeEstou.setEnabled(!ocupado);
    }

    private void aviso(int recurso) {
        Toast.makeText(activity, recurso, Toast.LENGTH_LONG).show();
    }

    private static String texto(EditText e) {
        return e.getText().toString().trim();
    }
}
