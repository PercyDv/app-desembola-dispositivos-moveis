package com.gestao.desembola.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class Sessao {

    private static final String ARQUIVO = "sessao";
    private static final String CHAVE_ID = "id_usuario";

    private Sessao() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public static void entrar(Context ctx, String idUsuario) {
        prefs(ctx).edit().putString(CHAVE_ID, idUsuario).apply();
    }

    public static String idUsuario(Context ctx) {
        return prefs(ctx).getString(CHAVE_ID, null);
    }

    public static void sair(Context ctx) {
        prefs(ctx).edit().remove(CHAVE_ID).apply();
    }
}
