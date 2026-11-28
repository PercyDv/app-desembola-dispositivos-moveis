package com.gestao.desembola.model;

/**
 * Endereço devolvido pela ViaCEP (campos usados pelo app).
 * Classe modelo da aula de ViaCEP, com o campo "complemento" (exercício 1).
 */
public class Endereco {

    private final String cep;
    private final String logradouro;
    private final String complemento;
    private final String bairro;
    private final String localidade;
    private final String uf;

    public Endereco(String cep, String logradouro, String complemento,
                    String bairro, String localidade, String uf) {
        this.cep = cep;
        this.logradouro = logradouro;
        this.complemento = complemento;
        this.bairro = bairro;
        this.localidade = localidade;
        this.uf = uf;
    }

    public String getCep() { return cep; }
    public String getLogradouro() { return logradouro; }
    public String getComplemento() { return complemento; }
    public String getBairro() { return bairro; }
    public String getLocalidade() { return localidade; }
    public String getUf() { return uf; }

    public String formatado() {
        String rua = logradouro.isEmpty() ? "(CEP geral da cidade)" : logradouro;
        return rua + "\n"
                + bairro + "\n"
                + localidade + " - " + uf + "\n"
                + "CEP: " + cep;
    }
}
