package com.gestao.desembola.repository;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Usuario;
import com.gestao.desembola.util.Datas;

import static com.gestao.desembola.db.DatabaseHelper.*;

public class UsuarioRepository {

    private final DatabaseHelper helper;

    public UsuarioRepository(DatabaseHelper helper) { this.helper = helper; }

    public void salvar(Usuario u) {
        ContentValues v = new ContentValues();
        v.put(COL_ID_USUARIO, u.getIdUsuario());
        v.put(COL_NOME, u.getNome());
        v.put(COL_EMAIL, u.getEmail());
        v.put(COL_SENHA, u.getSenha());
        v.put(COL_CRIADO_EM, Datas.agoraBr());
        helper.getWritableDatabase().insertOrThrow(T_USUARIO, null, v);
    }

    public Usuario buscarPorEmail(String email) {
        return buscarUm(COL_EMAIL + " = ?", email);
    }

    public Usuario buscarPorId(String idUsuario) {
        return buscarUm(COL_ID_USUARIO + " = ?", idUsuario);
    }

    public boolean emailJaCadastrado(String email) {
        SQLiteDatabase db = helper.getReadableDatabase();
        return DatabaseUtils.queryNumEntries(db, T_USUARIO, COL_EMAIL + " = ?", new String[]{email}) > 0;
    }

    private Usuario buscarUm(String where, String arg) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(T_USUARIO, null, where, new String[]{arg}, null, null, null)) {
            if (!c.moveToFirst()) return null;
            Usuario u = new Usuario();
            u.setIdUsuario(c.getString(c.getColumnIndexOrThrow(COL_ID_USUARIO)));
            u.setNome(c.getString(c.getColumnIndexOrThrow(COL_NOME)));
            u.setEmail(c.getString(c.getColumnIndexOrThrow(COL_EMAIL)));
            u.setSenha(c.getString(c.getColumnIndexOrThrow(COL_SENHA)));
            return u;
        }
    }
}
