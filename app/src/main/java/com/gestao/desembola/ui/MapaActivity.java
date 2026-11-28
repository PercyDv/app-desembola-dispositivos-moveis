package com.gestao.desembola.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.webkit.WebViewAssetLoader;

import com.gestao.desembola.R;
import com.gestao.desembola.model.PontoMapa;
import com.gestao.desembola.service.LocalGastoService;
import com.gestao.desembola.util.Datas;
import com.gestao.desembola.util.Geo;
import com.gestao.desembola.util.Localizacao;
import com.gestao.desembola.util.Moeda;
import com.gestao.desembola.util.Sessao;
import com.gestao.desembola.util.Telas;
import com.google.android.material.appbar.MaterialToolbar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Mapa de gastos: os gastos do mês que têm local, como marcadores no OpenStreetMap (Leaflet).
 *
 * A página (assets/mapa/mapa.html) é servida pelo WebViewAssetLoader em
 * https://appassets.androidplatform.net/... — o equivalente Android do "python3 -m http.server"
 * da apostila (seção 7.1): em file:// os tiles do OSM voltam 403 (sem Referer) e a Geolocation API
 * não funciona (exige contexto seguro).
 */
public class MapaActivity extends AppCompatActivity {

    public static final String EXTRA_PERIODO = "periodo";

    private static final String ESTADO_PERIODO = "periodo";
    private static final String HOST = WebViewAssetLoader.DEFAULT_DOMAIN;
    private static final String URL_MAPA = "https://" + HOST + "/assets/mapa/mapa.html";

    private LocalGastoService localService;
    private String idUsuario;
    private String periodo;

    private WebView webView;
    private TextView txtPeriodo, txtResumo;

    // Atualizados na thread principal; lidos pela ponte JS (outra thread).
    private volatile List<PontoMapa> pontos = new ArrayList<>();
    private volatile String pontosJson = "[]";

    // Pedido de localização da página (Geolocation API) aguardando a permissão do Android
    private String geoOrigem;
    private GeolocationPermissions.Callback geoCallback;

    private final ActivityResultLauncher<String[]> pedirPermissao =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> {
                        boolean concedida = Localizacao.temPermissao(this);
                        responderGeolocalizacao(concedida);
                        if (concedida) return;
                        if (!ActivityCompat.shouldShowRequestPermissionRationale(this,
                                android.Manifest.permission.ACCESS_FINE_LOCATION)
                                && !ActivityCompat.shouldShowRequestPermissionRationale(this,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION)) {
                            Localizacao.mostrarDialogoConfiguracoes(this);
                        } else {
                            Toast.makeText(this, R.string.loc_sem_permissao, Toast.LENGTH_SHORT).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        idUsuario = Sessao.idUsuario(this);
        if (idUsuario == null) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_mapa);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.menu_mapa);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        localService = new LocalGastoService(this);

        String inicial = getIntent().getStringExtra(EXTRA_PERIODO);
        if (inicial == null) inicial = Datas.periodoAtual();
        periodo = savedInstanceState != null
                ? savedInstanceState.getString(ESTADO_PERIODO, inicial) : inicial;

        txtPeriodo = findViewById(R.id.txtPeriodo);
        txtResumo = findViewById(R.id.txtResumo);
        webView = findViewById(R.id.webMapa);

        findViewById(R.id.btnMesAnterior).setOnClickListener(v -> mudarMes(-1));
        findViewById(R.id.btnProximoMes).setOnClickListener(v -> mudarMes(1));

        configurarWebView();
        carregarPontos();
        webView.loadUrl(URL_MAPA);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ESTADO_PERIODO, periodo);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            ((ViewGroup) webView.getParent()).removeView(webView);
            webView.destroy();
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------ dados

    private void mudarMes(int meses) {
        periodo = Datas.somarMeses(periodo, meses);
        carregarPontos();
        webView.evaluateJavascript("recarregarPontos()", null);   // chamada fixa, sem dados
    }

    private void carregarPontos() {
        txtPeriodo.setText(Datas.formatarPeriodo(periodo));
        List<PontoMapa> lista = localService.listarPontos(idUsuario, periodo);
        int total = localService.contarGastos(idUsuario, periodo);
        pontos = lista;
        pontosJson = paraJson(lista);
        txtResumo.setText(getString(R.string.mapa_resumo, lista.size(), total));
    }

    private String paraJson(List<PontoMapa> lista) {
        JSONArray array = new JSONArray();
        try {
            for (PontoMapa p : lista) {
                JSONObject o = new JSONObject();
                o.put("id", p.getIdGasto());
                o.put("descricao", p.getDescricao());
                o.put("valor", Moeda.formatar(p.getValor()));
                o.put("categoria", p.getCategoria().name());
                o.put("categoriaNome", p.getCategoria().getDescricao());
                o.put("data", Datas.isoParaBr(p.getData()));
                o.put("endereco", p.getEndereco());
                o.put("lat", p.getLatitude());
                o.put("lng", p.getLongitude());
                o.put("origem", p.getOrigemCoordenada());
                array.put(o);
            }
        } catch (JSONException e) {
            return "[]";
        }
        return array.toString();
    }

    // ------------------------------------------------------------ WebView

    private void configurarWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(false);          // nada de file://
        s.setAllowContentAccess(false);

        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.addJavascriptInterface(new PonteJs(), "Desembola");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (HOST.equals(uri.getHost())) return false;
                // links externos (ex.: atribuição do OSM) abrem no navegador, não dentro do app
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (RuntimeException ignorado) {
                    // sem navegador instalado: nada a fazer
                }
                return true;
            }
        });

        // A Geolocation API da página só funciona se o app tiver a permissão do Android.
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin,
                                                           GeolocationPermissions.Callback callback) {
                if (Localizacao.temPermissao(MapaActivity.this)) {
                    callback.invoke(origin, true, false);
                    return;
                }
                geoOrigem = origin;
                geoCallback = callback;
                Localizacao.mostrarExplicacao(MapaActivity.this,
                        () -> pedirPermissao.launch(Localizacao.PERMISSOES),
                        () -> responderGeolocalizacao(false));
            }
        });
    }

    private void responderGeolocalizacao(boolean concedida) {
        if (geoCallback != null) {
            geoCallback.invoke(geoOrigem, concedida, false);
            geoCallback = null;
        }
    }

    /** Única porta de comunicação página -> app. Só expõe leitura dos gastos do usuário logado. */
    private class PonteJs {

        @JavascriptInterface
        public String getPontos() {
            return pontosJson;
        }

        /** Soma dos gastos (com BigDecimal) num raio, em metros, ao redor de um ponto. */
        @JavascriptInterface
        public String somarRaio(double lat, double lng, double raioMetros) {
            BigDecimal total = BigDecimal.ZERO;
            int qtd = 0;
            for (PontoMapa p : pontos) {
                double d = Geo.haversineMetros(lat, lng, p.getLatitude(), p.getLongitude());
                if (d <= raioMetros) {
                    total = total.add(p.getValor());
                    qtd++;
                }
            }
            try {
                return new JSONObject().put("qtd", qtd).put("total", Moeda.formatar(total)).toString();
            } catch (JSONException e) {
                return "{}";
            }
        }
    }
}
