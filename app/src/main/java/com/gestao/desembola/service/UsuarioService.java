package com.gestao.desembola.service;

import android.content.Context;

import com.gestao.desembola.db.DatabaseHelper;
import com.gestao.desembola.model.Usuario;
import com.gestao.desembola.repository.UsuarioRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class UsuarioService {

    private final UsuarioRepository repository;

    public UsuarioService(Context context) {
        this.repository = new UsuarioRepository(DatabaseHelper.getInstance(context));
    }

    public Usuario cadastrar(String nome, String email, String senha) {
        if (nome == null || nome.trim().isEmpty())
            throw new IllegalArgumentException("Informe o nome para se cadastrar");
        email = email.trim().toLowerCase();
        validaEmail(email);
        validaSenha(senha);

        if (repository.emailJaCadastrado(email))
            throw new IllegalArgumentException("E-mail já cadastrado: " + email);

        Usuario u = new Usuario(nome.trim(), email, hash(senha));
        repository.salvar(u);

        return u;
    }

    public Usuario login(String email, String senha) {
        Usuario u = repository.buscarPorEmail(email.trim().toLowerCase());
        if (u == null) return null;
        return u.getSenha().equals(hash(senha)) ? u : null;
    }

    public Usuario buscarPorId(String idUsuario) {
        return idUsuario == null ? null : repository.buscarPorId(idUsuario);
    }

    public void validaEmail(String email) {
        int arroba = email.indexOf("@");
        if (arroba <= 0 || arroba == email.length() - 1)
            throw new IllegalArgumentException("E-mail inválido");
        if (!email.substring(arroba).contains("."))
            throw new IllegalArgumentException("E-mail inválido");
        if (email.contains(" "))
            throw new IllegalArgumentException("E-mail inválido");
    }

    public void validaSenha(String senha) {
        if (senha == null || senha.length() < 6)
            throw new IllegalArgumentException("A senha deve ter pelo menos 6 caracteres!");
    }

    private static String hash(String senha) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(senha.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
