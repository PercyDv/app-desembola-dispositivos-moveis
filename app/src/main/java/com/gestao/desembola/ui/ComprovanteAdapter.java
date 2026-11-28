package com.gestao.desembola.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.Natureza;

import java.util.List;


public class ComprovanteAdapter extends ArrayAdapter<Comprovante> {

    private static final int TAMANHO_MINIATURA = 120;

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
        @Override
        protected int sizeOf(String chave, Bitmap bmp) { return bmp.getByteCount(); }
    };


    public ComprovanteAdapter(Context context, List<Comprovante> comprovantes) {
        super(context, 0, comprovantes);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_comprovante, parent, false);
        }

        Comprovante comp = getItem(position);
        if (comp == null) return convertView;

        ImageView imgMiniatura = convertView.findViewById(R.id.imgMiniatura);
        TextView txtNatureza = convertView.findViewById(R.id.txtNatureza);
        TextView txtDescricao = convertView.findViewById(R.id.txtDescricao);
        TextView txtDetalhes = convertView.findViewById(R.id.txtDetalhes);

        boolean entrada = comp.getNatureza() == Natureza.ENTRADA;
        txtNatureza.setText(entrada ? "▲ ENTRADA" : "▼ SAÍDA");
        txtNatureza.setTextColor(ContextCompat.getColor(getContext(),
                entrada ? R.color.cor_entrada : R.color.cor_saida));

        String descricao = comp.getDescricao();
        txtDescricao.setText(descricao == null || descricao.isEmpty() ? "(sem descrição)" : descricao);

        String origem = comp.getOrigem().getDescricao();
        if (comp.getDescricaoLancamento() != null) origem += ": " + comp.getDescricaoLancamento();
        txtDetalhes.setText(comp.getTipo() + " • " + origem + " • " + comp.getDataCriacao());

        Bitmap miniatura = obterMiniatura(comp);
        if (miniatura != null) {
            imgMiniatura.setImageBitmap(miniatura);
        } else {
            imgMiniatura.setImageResource(comp.isFoto()
                    ? android.R.drawable.ic_menu_gallery
                    : android.R.drawable.ic_media_play);
        }

        return convertView;
    }

    private Bitmap obterMiniatura(Comprovante comp) {
        Bitmap bmp = CACHE.get(comp.getCaminho());
        if (bmp != null) return bmp;

        bmp = comp.isFoto()
                ? carregarMiniaturaFoto(comp.getCaminho(), TAMANHO_MINIATURA)
                : carregarMiniaturaVideo(comp.getCaminho(), TAMANHO_MINIATURA);
        if (bmp != null) CACHE.put(comp.getCaminho(), bmp);
        return bmp;
    }


    private static Bitmap carregarMiniaturaFoto(String caminho, int tamanhoAlvo) {
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(caminho, opcoes);
        if (opcoes.outWidth <= 0 || opcoes.outHeight <= 0) return null;

        int fator = 1;
        while (opcoes.outWidth / (fator * 2) >= tamanhoAlvo
                && opcoes.outHeight / (fator * 2) >= tamanhoAlvo) {
            fator *= 2;
        }

        opcoes.inJustDecodeBounds = false;
        opcoes.inSampleSize = fator;
        return BitmapFactory.decodeFile(caminho, opcoes);
    }

    private static Bitmap carregarMiniaturaVideo(String caminho, int tamanhoAlvo) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(caminho);
            Bitmap quadro = retriever.getFrameAtTime();
            if (quadro == null) return null;
            float escala = (float) tamanhoAlvo / Math.min(quadro.getWidth(), quadro.getHeight());
            if (escala >= 1f) return quadro;
            Bitmap reduzido = Bitmap.createScaledBitmap(quadro,
                    Math.round(quadro.getWidth() * escala), Math.round(quadro.getHeight() * escala), true);
            if (reduzido != quadro) quadro.recycle();
            return reduzido;
        } catch (RuntimeException e) {
            return null;
        } finally {
            try { retriever.release(); } catch (Exception ignorado) {}
        }
    }
}
