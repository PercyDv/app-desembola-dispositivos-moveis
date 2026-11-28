package com.gestao.desembola.service;

import com.gestao.desembola.model.Endereco;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente da API pública ViaCEP (aula "APIs, HTTP e consulta de CEP").
 * Chamar SEMPRE em thread de fundo: o Android proíbe rede na thread principal.
 */
public class ViaCepService {

    private static final String URL_BASE = "https://viacep.com.br/ws/";

    /** Erros "de negócio" (CEP inválido ou inexistente), separados dos erros de rede. */
    public static class CepException extends Exception {
        public CepException(String mensagem) {
            super(mensagem);
        }
    }

    /** GET https://viacep.com.br/ws/{CEP}/json/ (CEP com 8 dígitos, sem traço). */
    public static Endereco buscarEndereco(String cep)
            throws IOException, JSONException, CepException {
        URL url = new URL(URL_BASE + cep + "/json/");
        HttpURLConnection conexao = (HttpURLConnection) url.openConnection();
        try {
            conexao.setRequestMethod("GET");
            conexao.setRequestProperty("Accept", "application/json");
            conexao.setConnectTimeout(10000);
            conexao.setReadTimeout(10000);

            int status = conexao.getResponseCode();
            if (status == HttpURLConnection.HTTP_BAD_REQUEST) {
                throw new CepException("CEP em formato inválido");
            }
            if (status != HttpURLConnection.HTTP_OK) {
                throw new CepException("Erro no servidor (código " + status + ")");
            }

            String corpo = lerCorpo(conexao.getInputStream());
            JSONObject json = new JSONObject(corpo);

            // Pegadinha: CEP com formato certo mas inexistente volta 200 com "erro" no JSON.
            if (json.has("erro")) {
                throw new CepException("CEP não encontrado");
            }
            return paraEndereco(json);
        } finally {
            conexao.disconnect();
        }
    }

    /**
     * GET https://viacep.com.br/ws/{UF}/{cidade}/{logradouro}/json/
     * Devolve a lista de CEPs (uma rua longa pode ter vários, por faixa de numeração).
     * Cidade e logradouro precisam ter pelo menos 3 caracteres (regra da ViaCEP).
     */
    public static List<Endereco> buscarPorEndereco(String uf, String cidade, String logradouro)
            throws IOException, JSONException, CepException {
        if (uf == null || uf.trim().length() != 2
                || cidade == null || cidade.trim().length() < 3
                || logradouro == null || logradouro.trim().length() < 3) {
            throw new CepException("Informe UF, cidade e rua (mínimo 3 letras)");
        }
        URL url = new URL(URL_BASE + codificar(uf.trim()) + "/" + codificar(cidade.trim())
                + "/" + codificar(logradouro.trim()) + "/json/");
        HttpURLConnection conexao = (HttpURLConnection) url.openConnection();
        try {
            conexao.setRequestMethod("GET");
            conexao.setRequestProperty("Accept", "application/json");
            conexao.setConnectTimeout(10000);
            conexao.setReadTimeout(10000);

            int status = conexao.getResponseCode();
            if (status == HttpURLConnection.HTTP_BAD_REQUEST) {
                throw new CepException("Endereço em formato inválido");
            }
            if (status != HttpURLConnection.HTTP_OK) {
                throw new CepException("Erro no servidor (código " + status + ")");
            }

            JSONArray lista = new JSONArray(lerCorpo(conexao.getInputStream()));
            List<Endereco> enderecos = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                JSONObject json = lista.getJSONObject(i);
                if (!json.has("erro")) enderecos.add(paraEndereco(json));
            }
            return enderecos;
        } finally {
            conexao.disconnect();
        }
    }

    private static Endereco paraEndereco(JSONObject json) {
        // optString devolve "" se a chave não existir, em vez de lançar erro
        return new Endereco(
                json.optString("cep"),
                json.optString("logradouro"),
                json.optString("complemento"),
                json.optString("bairro"),
                json.optString("localidade"),
                json.optString("uf"));
    }

    private static String codificar(String texto) {
        try {
            // URLEncoder usa "+" para espaço; em caminho de URL o certo é %20
            return URLEncoder.encode(texto, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e); // UTF-8 sempre existe
        }
    }

    /** Lê o corpo da resposta em UTF-8 (para acentos como "Sé"). */
    static String lerCorpo(InputStream entrada) throws IOException {
        StringBuilder texto = new StringBuilder();
        try (BufferedReader leitor = new BufferedReader(
                new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                texto.append(linha);
            }
        }
        return texto.toString();
    }
}
