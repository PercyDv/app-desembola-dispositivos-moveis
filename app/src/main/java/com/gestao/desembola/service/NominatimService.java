package com.gestao.desembola.service;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Geocodificação com o Nominatim do OpenStreetMap (apostila de mapas, seções 6 e 7.5).
 * Regras da política de uso respeitadas:
 *  - no máximo 1 requisição por segundo (aqui, intervalo mínimo de 1,1 s);
 *  - User-Agent que identifica o app (o genérico do Java é recusado);
 *  - sem autocompletar e sem geocodificação em massa: só uma consulta por toque do usuário.
 * Chamar SEMPRE em thread de fundo.
 */
public class NominatimService {

    /** TROQUE o contato pelo e-mail real do responsável pelo app (exigência da política do OSM). */
    private static final String USER_AGENT =
            "Desembola/1.0 (app academico de financas; contato: seu-email@exemplo.com)";

    private static final String BASE = "https://nominatim.openstreetmap.org/";
    private static final long INTERVALO_MS = 1100;

    private static long ultimaConsulta = 0;

    /** Parte do endereço devolvida pela geocodificação reversa. Campos nunca são nulos. */
    public static class EnderecoOsm {
        public String cep = "";          // só dígitos; pode vir vazio ou incompleto
        public String logradouro = "";
        public String bairro = "";
        public String localidade = "";
        public String uf = "";
    }

    /** Coordenadas -> endereço. Devolve null se o OSM não conhece o ponto. */
    public static EnderecoOsm reverse(double lat, double lon) throws IOException, JSONException {
        String url = BASE + "reverse?format=jsonv2&addressdetails=1&zoom=18&accept-language=pt-BR"
                + "&lat=" + String.format(Locale.US, "%.6f", lat)
                + "&lon=" + String.format(Locale.US, "%.6f", lon);        // "lon", não "lng"
        JSONObject json = new JSONObject(get(url));
        if (json.has("error")) return null;
        JSONObject a = json.optJSONObject("address");
        if (a == null) return null;

        EnderecoOsm e = new EnderecoOsm();
        e.cep = a.optString("postcode").replaceAll("[^0-9]", "");
        e.logradouro = a.optString("road");
        e.bairro = primeiroPreenchido(a, "suburb", "neighbourhood", "city_district", "quarter");
        e.localidade = primeiroPreenchido(a, "city", "town", "village", "municipality");
        e.uf = ufDe(a);
        return e;
    }

    /** Endereço (texto livre) -> {latitude, longitude}. Devolve null se não achar. */
    public static double[] buscar(String consulta) throws IOException, JSONException {
        String url = BASE + "search?format=jsonv2&limit=1&countrycodes=br&accept-language=pt-BR&q="
                + codificar(consulta);
        JSONArray lista = new JSONArray(get(url));
        if (lista.length() == 0) return null;                              // lista pode vir vazia
        JSONObject primeiro = lista.getJSONObject(0);
        // lat e lon chegam como TEXTO no JSON
        return new double[]{
                Double.parseDouble(primeiro.getString("lat")),
                Double.parseDouble(primeiro.getString("lon"))
        };
    }

    // ---------------------------------------------------------------- HTTP

    private static synchronized String get(String endereco) throws IOException {
        esperarIntervalo();
        HttpURLConnection conexao = (HttpURLConnection) new URL(endereco).openConnection();
        try {
            conexao.setRequestMethod("GET");
            conexao.setRequestProperty("User-Agent", USER_AGENT);
            conexao.setRequestProperty("Accept", "application/json");
            conexao.setConnectTimeout(10000);
            conexao.setReadTimeout(10000);
            int status = conexao.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("Nominatim respondeu " + status);
            }
            return ViaCepService.lerCorpo(conexao.getInputStream());
        } finally {
            conexao.disconnect();
            ultimaConsulta = System.currentTimeMillis();
        }
    }

    private static void esperarIntervalo() throws IOException {
        long espera = ultimaConsulta + INTERVALO_MS - System.currentTimeMillis();
        if (espera > 0) {
            try {
                Thread.sleep(espera);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Consulta interrompida");
            }
        }
    }

    // ---------------------------------------------------------------- auxiliares

    private static String primeiroPreenchido(JSONObject a, String... chaves) {
        for (String chave : chaves) {
            String v = a.optString(chave);
            if (!v.isEmpty()) return v;
        }
        return "";
    }

    /** "ISO3166-2-lvl4": "BR-BA" -> "BA". Se faltar, converte o nome do estado. */
    private static String ufDe(JSONObject a) {
        String iso = a.optString("ISO3166-2-lvl4");
        if (iso.startsWith("BR-") && iso.length() == 5) return iso.substring(3);
        return ESTADOS.getOrDefault(a.optString("state").toLowerCase(Locale.ROOT), "");
    }

    private static String codificar(String texto) {
        try {
            return URLEncoder.encode(texto, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final Map<String, String> ESTADOS = new HashMap<>();
    static {
        String[][] t = {
                {"acre", "AC"}, {"alagoas", "AL"}, {"amapá", "AP"}, {"amazonas", "AM"},
                {"bahia", "BA"}, {"ceará", "CE"}, {"distrito federal", "DF"},
                {"espírito santo", "ES"}, {"goiás", "GO"}, {"maranhão", "MA"},
                {"mato grosso", "MT"}, {"mato grosso do sul", "MS"}, {"minas gerais", "MG"},
                {"pará", "PA"}, {"paraíba", "PB"}, {"paraná", "PR"}, {"pernambuco", "PE"},
                {"piauí", "PI"}, {"rio de janeiro", "RJ"}, {"rio grande do norte", "RN"},
                {"rio grande do sul", "RS"}, {"rondônia", "RO"}, {"roraima", "RR"},
                {"santa catarina", "SC"}, {"são paulo", "SP"}, {"sergipe", "SE"},
                {"tocantins", "TO"}
        };
        for (String[] par : t) ESTADOS.put(par[0], par[1]);
    }
}
