package com.gestao.desembola.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;

import com.gestao.desembola.R;

/**
 * Permissão de localização e leitura única da posição.
 * Mesmo fluxo da câmera: explicar -> pedir -> se negar para sempre, levar às Configurações.
 */
public final class Localizacao {

    public static final String[] PERMISSOES = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private static final long TIMEOUT_MS = 15_000;

    private Localizacao() {}

    /** Vale a fina (GPS) ou a aproximada (rede). */
    public static boolean temPermissao(Context ctx) {
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static boolean temPermissaoFina(Context ctx) {
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Explica a finalidade (LGPD) antes de o sistema mostrar o diálogo. */
    public static void mostrarExplicacao(Activity a, Runnable continuar, Runnable cancelar) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.loc_titulo_explicacao)
                .setMessage(R.string.loc_msg_explicacao)
                .setPositiveButton(R.string.permissao_continuar, (d, w) -> continuar.run())
                .setNegativeButton(R.string.permissao_agora_nao, (d, w) -> cancelar.run())
                .setOnCancelListener(d -> cancelar.run())
                .show();
    }

    public static void mostrarDialogoConfiguracoes(Activity a) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.permissao_titulo_negada)
                .setMessage(R.string.loc_msg_negada)
                .setPositiveButton(R.string.permissao_abrir_configuracoes, (d, w) -> {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", a.getPackageName(), null));
                    a.startActivity(i);
                })
                .setNegativeButton(R.string.permissao_cancelar, null)
                .show();
    }

    /**
     * Lê a posição UMA vez (sem acompanhar trajeto: LGPD). O resultado chega na thread principal;
     * null significa sem permissão, localização desligada ou tempo esgotado (15 s).
     * Com a permissão fina usa GPS e, se estiver desligado, a rede; só com a aproximada usa a rede.
     * Usa só a API da plataforma: getCurrentLocation (API 30+) ou requestSingleUpdate (abaixo).
     */
    @SuppressWarnings({"MissingPermission", "deprecation"})
    public static void obterPosicaoAtual(Context ctx, Consumer<Location> resultado) {
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        String provedor = null;
        if (lm != null && temPermissao(ctx)) {
            if (temPermissaoFina(ctx) && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                provedor = LocationManager.GPS_PROVIDER;
            } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                provedor = LocationManager.NETWORK_PROVIDER;
            }
        }
        if (provedor == null) {
            resultado.accept(null);
            return;
        }

        Handler principal = new Handler(Looper.getMainLooper());
        boolean[] entregue = {false};
        Runnable[] cancelar = {() -> { }};

        // entrega o resultado uma única vez (posição, ou null em caso de falha/timeout)
        Consumer<Location> unico = loc -> {
            if (entregue[0]) return;
            entregue[0] = true;
            principal.removeCallbacksAndMessages(null);
            resultado.accept(loc);
        };

        try {
            if (Build.VERSION.SDK_INT >= 30) {
                CancellationSignal sinal = new CancellationSignal();
                cancelar[0] = sinal::cancel;
                lm.getCurrentLocation(provedor, sinal, ContextCompat.getMainExecutor(ctx),
                        loc -> unico.accept(loc));
            } else {
                LocationListener ouvinte = new LocationListener() {
                    @Override public void onLocationChanged(Location loc) { unico.accept(loc); }
                    @Override public void onStatusChanged(String p, int status, Bundle extras) { }
                    @Override public void onProviderEnabled(String p) { }
                    @Override public void onProviderDisabled(String p) { unico.accept(null); }
                };
                cancelar[0] = () -> lm.removeUpdates(ouvinte);
                lm.requestSingleUpdate(provedor, ouvinte, Looper.getMainLooper());
            }
        } catch (SecurityException | IllegalArgumentException e) {
            unico.accept(null);
            return;
        }

        principal.postDelayed(() -> {
            if (entregue[0]) return;
            cancelar[0].run();
            unico.accept(null);
        }, TIMEOUT_MS);
    }
}
