package com.gestao.desembola.model;

import java.util.UUID;

public class Usuario {

    private String idUsuario;
    private String nome;
    private String email;
    private String senha;

    public Usuario() { this.idUsuario = UUID.randomUUID().toString(); }

    public Usuario(String nome, String email, String senha) {
        this();
        this.nome  = nome;
        this.email = email;
        this.senha = senha;
    }

    public String getIdUsuario() { return idUsuario; }

    public void setIdUsuario(String id) { this.idUsuario = id; }

    public String getNome()  { return nome; }

    public void setNome(String nome) { this.nome = nome; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getSenha() { return senha; }

    public void setSenha(String senha) { this.senha = senha; }
}
