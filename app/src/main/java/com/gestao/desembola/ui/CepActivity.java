package com.gestao.desembola.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.gestao.desembola.R;
import com.gestao.desembola.model.Endereco;
import com.gestao.desembola.service.ViaCepService;
import com.gestao.desembola.util.Telas;
import com.google.android.material.appbar.MaterialToolbar;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Consulta de CEP (aula "APIs, HTTP e consulta de CEP com ViaCEP").
 * A rede só é acessada na thread de fundo; a tela só é alterada na thread principal.
 */
public class CepActivity extends AppCompatActivity {

    private EditText edtCep;
    private Button btnBuscar;
    private ProgressBar progresso;
    private TextView txtResultado;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handlerTela = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cep);
        Telas.aplicarMargensDoSistema(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.menu_cep);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        edtCep = findViewById(R.id.edtCep);
        btnBuscar = findViewById(R.id.btnBuscar);
        progresso = findViewById(R.id.progresso);
        txtResultado = findViewById(R.id.txtResultado);

        btnBuscar.setOnClickListener(v -> buscarCep());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void buscarCep() {
        String cep = edtCep.getText().toString().replaceAll("[^0-9]", "");
        if (cep.length() != 8) {                       // valida no app, antes de chamar a API
            edtCep.setError("Digite um CEP com 8 números");
            return;
        }

        mostrarCarregando(true);
        txtResultado.setText("");

        executor.execute(() -> {
            String mensagem;
            try {
                Endereco endereco = ViaCepService.buscarEndereco(cep);
                mensagem = endereco.formatado();
            } catch (ViaCepService.CepException e) {
                mensagem = e.getMessage();
            } catch (IOException e) {
                mensagem = "Falha de conexão. Verifique a internet.";
            } catch (JSONException e) {
                mensagem = "Resposta inválida do servidor.";
            }

            String resultado = mensagem;               // effectively final para a lambda
            handlerTela.post(() -> {
                mostrarCarregando(false);
                txtResultado.setText(resultado);
            });
        });
    }

    private void mostrarCarregando(boolean carregando) {
        progresso.setVisibility(carregando ? View.VISIBLE : View.GONE);
        btnBuscar.setEnabled(!carregando);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
