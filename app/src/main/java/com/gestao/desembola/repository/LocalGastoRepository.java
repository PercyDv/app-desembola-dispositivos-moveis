package com.gestao.desembola.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Categoria;
import com.gestao.desembola.model.LocalGasto;
import com.gestao.desembola.model.PontoMapa;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.gestao.desembola.db.DatabaseHelper.*;

/** Acesso à tabela local_gasto. Sempre com consultas parametrizadas (?), nunca concatenando texto. */
public class LocalGastoRepository {

    private final DatabaseHelper helper;

    public LocalGastoRepository(DatabaseHelper helper) { this.helper = helper; }

    /** INSERT ou, se o gasto já tem local, substitui. */
    public void salvar(LocalGasto l) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_GASTO, l.getIdGasto());
        v.put(COL_CEP, l.getCep());
        v.put(COL_LOGRADOURO, l.getLogradouro());
        v.put(COL_NUMERO, l.getNumero());
        v.put(COL_BAIRRO, l.getBairro());
        v.put(COL_LOCALIDADE, l.getLocalidade());
        v.put(COL_UF, l.getUf());
        if (l.temCoordenadas()) {
            v.put(COL_LATITUDE, l.getLatitude());
            v.put(COL_LONGITUDE, l.getLongitude());
            v.put(COL_ORIGEM_COORD, l.getOrigemCoordenada());
        } else {
            v.putNull(COL_LATITUDE);
            v.putNull(COL_LONGITUDE);
            v.putNull(COL_ORIGEM_COORD);
        }
        helper.getWritableDatabase()
                .insertWithOnConflict(T_LOCAL_GASTO, null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public LocalGasto buscar(String idGasto) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(T_LOCAL_GASTO, null, COL_ID_GASTO + " = ?",
                new String[]{idGasto}, null, null, null)) {
            if (!c.moveToFirst()) return null;
            LocalGasto l = new LocalGasto();
            l.setIdGasto(c.getString(c.getColumnIndexOrThrow(COL_ID_GASTO)));
            l.setCep(c.getString(c.getColumnIndexOrThrow(COL_CEP)));
            l.setLogradouro(c.getString(c.getColumnIndexOrThrow(COL_LOGRADOURO)));
            l.setNumero(c.getString(c.getColumnIndexOrThrow(COL_NUMERO)));
            l.setBairro(c.getString(c.getColumnIndexOrThrow(COL_BAIRRO)));
            l.setLocalidade(c.getString(c.getColumnIndexOrThrow(COL_LOCALIDADE)));
            l.setUf(c.getString(c.getColumnIndexOrThrow(COL_UF)));
            int iLat = c.getColumnIndexOrThrow(COL_LATITUDE);
            int iLon = c.getColumnIndexOrThrow(COL_LONGITUDE);
            if (!c.isNull(iLat) && !c.isNull(iLon)) {
                l.setCoordenadas(c.getDouble(iLat), c.getDouble(iLon),
                        c.getString(c.getColumnIndexOrThrow(COL_ORIGEM_COORD)));
            }
            return l;
        }
    }

    public int remover(String idGasto) {
        return helper.getWritableDatabase()
                .delete(T_LOCAL_GASTO, COL_ID_GASTO + " = ?", new String[]{idGasto});
    }

    /** Gastos do usuário no mês que têm coordenadas (viram marcadores no mapa). */
    public List<PontoMapa> listarPontos(String idUsuario, String periodo) {
        String sql = "SELECT g." + COL_ID_GASTO + ", g." + COL_DESCRICAO + ", g." + COL_VALOR
                + ", g." + COL_CATEGORIA + ", g." + COL_DATA_GASTO
                + ", l." + COL_LOGRADOURO + ", l." + COL_NUMERO + ", l." + COL_BAIRRO
                + ", l." + COL_LOCALIDADE + ", l." + COL_UF
                + ", l." + COL_LATITUDE + ", l." + COL_LONGITUDE + ", l." + COL_ORIGEM_COORD
                + " FROM " + T_GASTO + " g"
                + " JOIN " + T_CONSUMO + " c ON c." + COL_ID_CONSUMO + " = g." + COL_ID_CONSUMO
                + " JOIN " + T_LOCAL_GASTO + " l ON l." + COL_ID_GASTO + " = g." + COL_ID_GASTO
                + " WHERE c." + COL_ID_USUARIO + " = ? AND c." + COL_PERIODO + " = ?"
                + " AND l." + COL_LATITUDE + " IS NOT NULL AND l." + COL_LONGITUDE + " IS NOT NULL"
                + " ORDER BY g." + COL_DATA_GASTO;
        List<PontoMapa> pontos = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, new String[]{idUsuario, periodo})) {
            while (c.moveToNext()) {
                LocalGasto endereco = new LocalGasto();
                endereco.setLogradouro(c.getString(5));
                endereco.setNumero(c.getString(6));
                endereco.setBairro(c.getString(7));
                endereco.setLocalidade(c.getString(8));
                endereco.setUf(c.getString(9));
                pontos.add(new PontoMapa(
                        c.getString(0),
                        c.getString(1),
                        new BigDecimal(c.getString(2)),
                        Categoria.valueOf(c.getString(3)),
                        c.getString(4),
                        endereco.enderecoResumido(),
                        c.getDouble(10),
                        c.getDouble(11),
                        c.getString(12)));
            }
        }
        return pontos;
    }

    /** Total de gastos do usuário no mês (com ou sem local), para o aviso "X de Y têm local". */
    public int contarGastos(String idUsuario, String periodo) {
        String sql = "SELECT COUNT(*) FROM " + T_GASTO + " g JOIN " + T_CONSUMO + " c ON c."
                + COL_ID_CONSUMO + " = g." + COL_ID_CONSUMO
                + " WHERE c." + COL_ID_USUARIO + " = ? AND c." + COL_PERIODO + " = ?";
        return (int) DatabaseUtils.longForQuery(helper.getReadableDatabase(), sql,
                new String[]{idUsuario, periodo});
    }
}
