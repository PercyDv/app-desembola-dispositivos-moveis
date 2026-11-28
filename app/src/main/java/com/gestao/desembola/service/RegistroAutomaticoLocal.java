package com.gestao.desembola.service;

import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Endereco;
import com.gestao.desembola.model.LocalGasto;
import com.gestao.desembola.util.Localizacao;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Registra o local de um gasto DEPOIS de ele ser salvo, sem prender a tela de lançamento.
 * Usa o contexto do aplicativo, então continua mesmo que a tela já tenha fechado.
 * Só age se a permissão de localização já foi concedida (nunca pede permissão aqui).
 */
public final class RegistroAutomaticoLocal {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler TELA = new Handler(Looper.getMainLooper());

    private RegistroAutomaticoLocal() {}

    /** Chamar na thread principal, com o gasto já gravado (o local tem chave estrangeira para ele). */
    public static void registrar(Context contexto, String idGasto) {
        Context app = contexto.getApplicationContext();
        if (idGasto == null || !Localizacao.temPermissao(app)) return;

        Localizacao.obterPosicaoAtual(app, (Location loc) -> {
            if (loc == null) {
                avisar(app, R.string.auto_local_falhou);
                return;
            }
            double lat = loc.getLatitude();
            double lon = loc.getLongitude();
            EXECUTOR.execute(() -> gravar(app, idGasto, lat, lon));
        });
    }

    private static void gravar(Context app, String idGasto, double lat, double lon) {
        LocalGasto local = new LocalGasto();
        local.setCoordenadas(lat, lon, LocalGasto.ORIGEM_GPS);   // o GPS é sempre guardado

        try {
            GeocodificacaoService.Resultado r = GeocodificacaoService.descobrirEndereco(lat, lon);
            if (r.osm != null) {
                local.setLogradouro(r.osm.logradouro);
                local.setBairro(r.osm.bairro);
                local.setLocalidade(r.osm.localidade);
                local.setUf(r.osm.uf);
            }
            // Só grava o CEP se for inequívoco; com vários candidatos o usuário não está
            // na tela para escolher, então o CEP fica em branco (editável depois).
            if (r.candidatos.size() == 1) {
                Endereco e = r.candidatos.get(0);
                local.setCep(e.getCep().replaceAll("[^0-9]", ""));
                if (!e.getLogradouro().isEmpty()) local.setLogradouro(e.getLogradouro());
                if (!e.getBairro().isEmpty()) local.setBairro(e.getBairro());
                if (!e.getLocalidade().isEmpty()) local.setLocalidade(e.getLocalidade());
                if (!e.getUf().isEmpty()) local.setUf(e.getUf());
            }
        } catch (IOException | JSONException e) {
            // sem internet: fica só com as coordenadas, que já bastam para o mapa
        }

        try {
            new LocalGastoService(app).salvar(idGasto, local);
            avisar(app, R.string.auto_local_ok);
        } catch (RuntimeException e) {
            // por exemplo, o gasto foi excluído antes de o GPS responder: nada a gravar
        }
    }

    private static void avisar(Context app, int recurso) {
        TELA.post(() -> Toast.makeText(app, recurso, Toast.LENGTH_SHORT).show());
    }
}
