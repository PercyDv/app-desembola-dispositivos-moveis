package com.gestao.desembola.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.OrigemLancamento;

import java.io.File;

public final class Arquivos {

    private Arquivos() {}


    public static File criarArquivo(Context ctx, String tipo, OrigemLancamento origem) {
        boolean foto = Comprovante.TIPO_FOTO.equals(tipo);
        File pasta = ctx.getExternalFilesDir(foto ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_MOVIES);
        String nome = (foto ? "COMPROVANTE_" : "VIDEO_")
                + origem.getNatureza().name() + "_"
                + Datas.carimbo()
                + (foto ? ".jpg" : ".mp4");
        return new File(pasta, nome);
    }

    public static Uri obterUri(Context ctx, File arquivo) {
        return FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", arquivo);
    }

    public static void abrir(Context ctx, Comprovante comprovante) {
        File arquivo = new File(comprovante.getCaminho());
        if (!arquivo.exists()) {
            Toast.makeText(ctx, "Arquivo não encontrado", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(obterUri(ctx, arquivo), comprovante.isFoto() ? "image/*" : "video/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            ctx.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(ctx, "Nenhum app para abrir este arquivo", Toast.LENGTH_SHORT).show();
        }
    }

    public static void apagar(String caminho) {
        if (caminho == null) return;
        File arquivo = new File(caminho);
        if (arquivo.exists())
            arquivo.delete();
    }
}
