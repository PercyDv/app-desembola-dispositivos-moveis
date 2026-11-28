package com.gestao.desembola.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Categoria;
import com.gestao.desembola.model.Consumo;
import com.gestao.desembola.model.Gasto;
import com.gestao.desembola.model.Saldo;
import com.gestao.desembola.model.SaldoExtra;
import com.gestao.desembola.model.TipoClassificacao;
import com.gestao.desembola.util.Datas;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.gestao.desembola.db.DatabaseHelper.*;

public class ConsumoRepository {

    private final DatabaseHelper helper;

    public ConsumoRepository(DatabaseHelper helper) { this.helper = helper; }

    private static String[] args(String... valores) { return valores; }

    public Consumo salvar(Consumo c) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_CONSUMO, c.getId());
        v.put(COL_ID_USUARIO, c.getIdUsuario());
        v.put(COL_PERIODO, c.getPeriodo());
        helper.getWritableDatabase().insertOrThrow(T_CONSUMO, null, v);
        return c;
    }

    public Consumo buscarPorPeriodo(String idUsuario, String periodo) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(T_CONSUMO, null,
                COL_ID_USUARIO + " = ? AND " + COL_PERIODO + " = ?", args(idUsuario, periodo),
                null, null, null)) {
            return c.moveToFirst() ? mapConsumo(c) : null;
        }
    }

    public List<Consumo> listarPorUsuario(String idUsuario) {
        List<Consumo> lista = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // SELECT * FROM consumo WHERE id_usuario = ? ORDER BY periodo DESC
        try (Cursor c = db.query(T_CONSUMO, null, COL_ID_USUARIO + " = ?", args(idUsuario),
                null, null, COL_PERIODO + " DESC")) {
            while (c.moveToNext()) lista.add(mapConsumo(c));
        }
        return lista;
    }

    private Consumo mapConsumo(Cursor c) {
        Consumo consumo = new Consumo();
        consumo.setId(c.getString(c.getColumnIndexOrThrow(COL_ID_CONSUMO)));
        consumo.setIdUsuario(c.getString(c.getColumnIndexOrThrow(COL_ID_USUARIO)));
        consumo.setPeriodo(c.getString(c.getColumnIndexOrThrow(COL_PERIODO)));
        return consumo;
    }

    public void salvarSaldo(Saldo s) {
        ContentValues v = valoresSaldo(s);
        v.put(COL_ID_SALDO, s.getIdSaldo());
        helper.getWritableDatabase().insertOrThrow(T_SALDO, null, v);
    }

    public int atualizarSaldo(Saldo s) {
        return helper.getWritableDatabase().update(T_SALDO, valoresSaldo(s),
                COL_ID_SALDO + " = ?", args(s.getIdSaldo()));
    }

    public int removerSaldo(String idSaldo) {
        return helper.getWritableDatabase().delete(T_SALDO, COL_ID_SALDO + " = ?", args(idSaldo));
    }

    public List<Saldo> listarSaldos(String idConsumo) {
        List<Saldo> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_SALDO, null,
                COL_ID_CONSUMO + " = ?", args(idConsumo), null, null, COL_DESCRICAO)) {
            while (c.moveToNext()) {
                Saldo s = new Saldo();
                s.setIdSaldo(c.getString(c.getColumnIndexOrThrow(COL_ID_SALDO)));
                preencherSaldo(s, c);
                lista.add(s);
            }
        }
        return lista;
    }

    public Saldo buscarSaldo(String idSaldo) {
        try (Cursor c = helper.getReadableDatabase().query(T_SALDO, null,
                COL_ID_SALDO + " = ?", args(idSaldo), null, null, null)) {
            if (!c.moveToFirst()) return null;
            Saldo s = new Saldo();
            s.setIdSaldo(idSaldo);
            preencherSaldo(s, c);
            return s;
        }
    }

    public void salvarSaldoExtra(SaldoExtra s) {
        ContentValues v = valoresSaldo(s);
        v.put(COL_ID_SALDO_EXTRA, s.getIdSaldoExtra());
        helper.getWritableDatabase().insertOrThrow(T_SALDO_EXTRA, null, v);
    }

    public int atualizarSaldoExtra(SaldoExtra s) {
        return helper.getWritableDatabase().update(T_SALDO_EXTRA, valoresSaldo(s),
                COL_ID_SALDO_EXTRA + " = ?", args(s.getIdSaldoExtra()));
    }

    public int removerSaldoExtra(String idSaldoExtra) {
        return helper.getWritableDatabase().delete(T_SALDO_EXTRA,
                COL_ID_SALDO_EXTRA + " = ?", args(idSaldoExtra));
    }

    public List<SaldoExtra> listarSaldosExtra(String idConsumo) {
        List<SaldoExtra> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_SALDO_EXTRA, null,
                COL_ID_CONSUMO + " = ?", args(idConsumo), null, null, COL_DESCRICAO)) {
            while (c.moveToNext()) {
                SaldoExtra s = new SaldoExtra();
                s.setIdSaldoExtra(c.getString(c.getColumnIndexOrThrow(COL_ID_SALDO_EXTRA)));
                preencherSaldo(s, c);
                lista.add(s);
            }
        }
        return lista;
    }

    public SaldoExtra buscarSaldoExtra(String idSaldoExtra) {
        try (Cursor c = helper.getReadableDatabase().query(T_SALDO_EXTRA, null,
                COL_ID_SALDO_EXTRA + " = ?", args(idSaldoExtra), null, null, null)) {
            if (!c.moveToFirst()) return null;
            SaldoExtra s = new SaldoExtra();
            s.setIdSaldoExtra(idSaldoExtra);
            preencherSaldo(s, c);
            return s;
        }
    }

    private ContentValues valoresSaldo(Saldo s) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_CONSUMO, s.getIdConsumo());
        v.put(COL_DESCRICAO, s.getDescricao());
        v.put(COL_VALOR, s.getValor().toPlainString());
        v.put(COL_TIPO, s.getTipo().name());
        return v;
    }

    private void preencherSaldo(Saldo s, Cursor c) {
        s.setIdConsumo(c.getString(c.getColumnIndexOrThrow(COL_ID_CONSUMO)));
        s.setDescricao(c.getString(c.getColumnIndexOrThrow(COL_DESCRICAO)));
        s.setValor(new BigDecimal(c.getString(c.getColumnIndexOrThrow(COL_VALOR))));
        s.setTipo(TipoClassificacao.valueOf(c.getString(c.getColumnIndexOrThrow(COL_TIPO))));
    }

    public void salvarGasto(Gasto g) {
        ContentValues v = valoresGasto(g);
        v.put(COL_ID_GASTO, g.getIdGasto());
        helper.getWritableDatabase().insertOrThrow(T_GASTO, null, v);
    }

    public int atualizarGasto(Gasto g) {
        return helper.getWritableDatabase().update(T_GASTO, valoresGasto(g),
                COL_ID_GASTO + " = ?", args(g.getIdGasto()));
    }

    public int removerGasto(String idGasto) {
        return helper.getWritableDatabase().delete(T_GASTO, COL_ID_GASTO + " = ?", args(idGasto));
    }

    public List<Gasto> listarGastos(String idConsumo) {
        List<Gasto> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_GASTO, null,
                COL_ID_CONSUMO + " = ?", args(idConsumo), null, null, COL_DATA_GASTO + " DESC")) {
            while (c.moveToNext()) lista.add(mapGasto(c));
        }
        return lista;
    }

    public Gasto buscarGasto(String idGasto) {
        try (Cursor c = helper.getReadableDatabase().query(T_GASTO, null,
                COL_ID_GASTO + " = ?", args(idGasto), null, null, null)) {
            return c.moveToFirst() ? mapGasto(c) : null;
        }
    }

    private ContentValues valoresGasto(Gasto g) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_CONSUMO, g.getIdConsumo());
        v.put(COL_DESCRICAO, g.getDescricao());
        v.put(COL_VALOR, g.getValor().toPlainString());
        v.put(COL_DATA_GASTO, g.getData());
        v.put(COL_CATEGORIA, g.getCategoria().name());
        v.put(COL_TIPO, g.getTipo().name());
        return v;
    }

    private Gasto mapGasto(Cursor c) {
        Gasto g = new Gasto();
        g.setIdGasto(c.getString(c.getColumnIndexOrThrow(COL_ID_GASTO)));
        g.setIdConsumo(c.getString(c.getColumnIndexOrThrow(COL_ID_CONSUMO)));
        g.setDescricao(c.getString(c.getColumnIndexOrThrow(COL_DESCRICAO)));
        g.setValor(new BigDecimal(c.getString(c.getColumnIndexOrThrow(COL_VALOR))));
        g.setData(c.getString(c.getColumnIndexOrThrow(COL_DATA_GASTO)));
        g.setCategoria(Categoria.valueOf(c.getString(c.getColumnIndexOrThrow(COL_CATEGORIA))));
        g.setTipo(TipoClassificacao.valueOf(c.getString(c.getColumnIndexOrThrow(COL_TIPO))));
        return g;
    }
    public long registrarSimulacao(String idUsuario, BigDecimal aporte, BigDecimal percentual,
                                   int meses, BigDecimal resultado) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_USUARIO, idUsuario);
        v.put(COL_APORTE, aporte.toPlainString());
        v.put(COL_PERCENTUAL, percentual.toPlainString());
        v.put(COL_MESES, meses);
        v.put(COL_RESULTADO, resultado.toPlainString());
        v.put(COL_SIMULADO_EM, Datas.agoraBr());
        return helper.getWritableDatabase().insert(T_SIMULACAO, null, v);
    }
}
