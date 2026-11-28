package com.gestao.desembola.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Usuario;
import com.gestao.desembola.service.UsuarioService;
import com.gestao.desembola.util.Sessao;
import com.gestao.desembola.util.Telas;

public class LoginActivity extends AppCompatActivity {

    private UsuarioService usuarioService;
    private EditText edtNome, edtEmail, edtSenha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        usuarioService = new UsuarioService(this);

        if (usuarioService.buscarPorId(Sessao.idUsuario(this)) != null) {
            abrirPrincipal();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        edtNome = findViewById(R.id.edtNome);
        edtEmail = findViewById(R.id.edtEmail);
        edtSenha = findViewById(R.id.edtSenha);
        Button btnEntrar = findViewById(R.id.btnEntrar);
        Button btnCadastrar = findViewById(R.id.btnCadastrar);

        btnEntrar.setOnClickListener(v -> fazerLogin());
        btnCadastrar.setOnClickListener(v -> cadastrarUsuario());
    }

    private void fazerLogin() {
        String email = edtEmail.getText().toString();
        String senha = edtSenha.getText().toString();
        if (email.trim().isEmpty() || senha.isEmpty()) {
            Toast.makeText(this, "Informe e-mail e senha", Toast.LENGTH_SHORT).show();
            return;
        }

        Usuario usuario = usuarioService.login(email, senha);
        if (usuario == null) {
            Toast.makeText(this, "E-mail ou senha incorretos.", Toast.LENGTH_LONG).show();
            return;
        }
        Sessao.entrar(this, usuario.getIdUsuario());
        Toast.makeText(this, "Bem-vindo(a), " + usuario.getNome() + "!", Toast.LENGTH_SHORT).show();
        abrirPrincipal();
    }

    private void cadastrarUsuario() {
        try {
            Usuario usuario = usuarioService.cadastrar(
                    edtNome.getText().toString(),
                    edtEmail.getText().toString(),
                    edtSenha.getText().toString());
            Sessao.entrar(this, usuario.getIdUsuario());
            Toast.makeText(this, "Cadastro realizado! Bem-vindo(a), " + usuario.getNome() + "!",
                    Toast.LENGTH_SHORT).show();
            abrirPrincipal();
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void abrirPrincipal() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
