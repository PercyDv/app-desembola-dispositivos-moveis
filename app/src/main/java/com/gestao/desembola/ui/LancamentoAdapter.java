package com.gestao.desembola.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Lancamento;
import com.gestao.desembola.util.Moeda;

import java.util.List;

public class LancamentoAdapter extends ArrayAdapter<Lancamento> {

    public LancamentoAdapter(Context context, List<Lancamento> lancamentos) {
        super(context, 0, lancamentos);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_lancamento, parent, false);
        }

        Lancamento l = getItem(position);
        if (l == null) return convertView;

        TextView txtDescricao = convertView.findViewById(R.id.txtDescricao);
        TextView txtDetalhes = convertView.findViewById(R.id.txtDetalhes);
        TextView txtValor = convertView.findViewById(R.id.txtValor);
        TextView txtAnexos = convertView.findViewById(R.id.txtAnexos);

        txtDescricao.setText(l.getDescricao());
        txtDetalhes.setText(l.getDetalhe());

        txtValor.setText((l.isEntrada() ? "+ " : "− ") + Moeda.formatar(l.getValor()));
        txtValor.setTextColor(ContextCompat.getColor(getContext(),
                l.isEntrada() ? R.color.cor_entrada : R.color.cor_saida));

        txtAnexos.setText(l.getQtdComprovantes() > 0 ? "📎 " + l.getQtdComprovantes() : "");

        return convertView;
    }
}
