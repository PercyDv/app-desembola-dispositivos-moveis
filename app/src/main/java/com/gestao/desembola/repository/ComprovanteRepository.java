package com.gestao.desembola.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Comprovante;
import com.gestao.desembola.model.Natureza;
import com.gestao.desembola.model.OrigemLancamento;

import java.util.ArrayList;
import java.util.List;

import static com.gestao.desembola.db.DatabaseHelper.*;

public class ComprovanteRepository {

    private final DatabaseHelper helper;

    public ComprovanteRepository(DatabaseHelper helper) { this.helper = helper; }

    public long inserir(Comprovante comp) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(COL_ID_USUARIO, comp.getIdUsuario());
        valores.put(COL_TIPO, comp.getTipo());
        valores.put(COL_NATUREZA, comp.getNatureza().name());
        valores.put(COL_ORIGEM, comp.getOrigem().name());
        valores.put(COL_ID_LANCAMENTO, comp.getIdLancamento());
        valores.put(COL_CAMINHO, comp.getCaminho());
        valores.put(COL_DESCRICAO, comp.getDescricao());
        valores.put(COL_DATA_CRIACAO, comp.getDataCriacao());
        return db.insert(T_COMPROVANTE, null, valores);
    }

    public List<Comprovante> listarPorLancamento(OrigemLancamento origem, String idLancamento) {
        List<Comprovante> lista = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.query(T_COMPROVANTE, null,
                COL_ORIGEM + " = ? AND " + COL_ID_LANCAMENTO + " = ?",
                new String[]{origem.name(), idLancamento},
                null, null, COL_ID + " DESC");
        try {
            while (cursor.moveToNext()) lista.add(map(cursor));
        } finally {
            cursor.close();
        }
        return lista;
    }

    public List<Comprovante> listarPorUsuario(String idUsuario, Natureza filtro) {
        String sql =
                "SELECT c.*, COALESCE(s." + COL_DESCRICAO + ", se." + COL_DESCRICAO + ", g." + COL_DESCRICAO + ") AS desc_lancamento " +
                "FROM " + T_COMPROVANTE + " c " +
                "LEFT JOIN " + T_SALDO + " s ON c." + COL_ORIGEM + " = 'SALDO' AND s." + COL_ID_SALDO + " = c." + COL_ID_LANCAMENTO + " " +
                "LEFT JOIN " + T_SALDO_EXTRA + " se ON c." + COL_ORIGEM + " = 'SALDO_EXTRA' AND se." + COL_ID_SALDO_EXTRA + " = c." + COL_ID_LANCAMENTO + " " +
                "LEFT JOIN " + T_GASTO + " g ON c." + COL_ORIGEM + " = 'GASTO' AND g." + COL_ID_GASTO + " = c." + COL_ID_LANCAMENTO + " " +
                "WHERE c." + COL_ID_USUARIO + " = ?" +
                (filtro != null ? " AND c." + COL_NATUREZA + " = ?" : "") +
                " ORDER BY c." + COL_ID + " DESC";
        String[] args = filtro != null ? new String[]{idUsuario, filtro.name()} : new String[]{idUsuario};

        List<Comprovante> lista = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, args)) {
            int idxDesc = cursor.getColumnIndexOrThrow("desc_lancamento");
            while (cursor.moveToNext()) {
                Comprovante comp = map(cursor);
                comp.setDescricaoLancamento(cursor.getString(idxDesc));
                lista.add(comp);
            }
        }
        return lista;
    }

    public long contarPorLancamento(OrigemLancamento origem, String idLancamento) {
        return DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), T_COMPROVANTE,
                COL_ORIGEM + " = ? AND " + COL_ID_LANCAMENTO + " = ?",
                new String[]{origem.name(), idLancamento});
    }

    private Comprovante map(Cursor c) {
        return new Comprovante(
                c.getLong(c.getColumnIndexOrThrow(COL_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_ID_USUARIO)),
                c.getString(c.getColumnIndexOrThrow(COL_TIPO)),
                OrigemLancamento.valueOf(c.getString(c.getColumnIndexOrThrow(COL_ORIGEM))),
                c.getString(c.getColumnIndexOrThrow(COL_ID_LANCAMENTO)),
                c.getString(c.getColumnIndexOrThrow(COL_CAMINHO)),
                c.getString(c.getColumnIndexOrThrow(COL_DESCRICAO)),
                c.getString(c.getColumnIndexOrThrow(COL_DATA_CRIACAO)));
    }

    public int atualizarDescricao(long id, String novaDescricao) {
        ContentValues valores = new ContentValues();
        valores.put(COL_DESCRICAO, novaDescricao);
        return helper.getWritableDatabase().update(T_COMPROVANTE, valores,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int excluir(long id) {
        return helper.getWritableDatabase().delete(T_COMPROVANTE,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
    }
}
