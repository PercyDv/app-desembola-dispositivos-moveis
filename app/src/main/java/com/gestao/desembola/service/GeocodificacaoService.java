package com.gestao.desembola.service;

import com.gestao.desembola.model.Endereco;

import org.json.JSONException;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Junta GPS, Nominatim e ViaCEP.
 *   coordenadas -> (Nominatim /reverse) -> endereço -> (ViaCEP) -> CEP
 *   CEP/endereço -> (Nominatim /search) -> coordenadas
 * Chamar SEMPRE em thread de fundo.
 */
public class GeocodificacaoService {

    /** Resultado do "Onde estou?". osm é null se o OSM não conhece o ponto. */
    public static class Resultado {
        public final NominatimService.EnderecoOsm osm;
        public final List<Endereco> candidatos;   // CEPs possíveis (0, 1 ou vários)

        Resultado(NominatimService.EnderecoOsm osm, List<Endereco> candidatos) {
            this.osm = osm;
            this.candidatos = candidatos;
        }
    }

    private static final String[] TIPOS_LOGRADOURO = {
            "rua", "avenida", "travessa", "alameda", "praça", "estrada", "rodovia",
            "largo", "ladeira", "beco", "viaduto", "via"
    };

    /** Coordenadas do GPS -> endereço + CEP(s) possível(is). */
    public static Resultado descobrirEndereco(double lat, double lon)
            throws IOException, JSONException {
        NominatimService.EnderecoOsm osm = NominatimService.reverse(lat, lon);
        List<Endereco> candidatos = new ArrayList<>();
        if (osm == null) return new Resultado(null, candidatos);

        // 1) O OSM trouxe um CEP completo? Confirma e completa os dados no ViaCEP.
        //    (No Brasil o CEP do OSM costuma faltar ou estar incompleto.)
        if (osm.cep.length() == 8) {
            try {
                candidatos.add(ViaCepService.buscarEndereco(osm.cep));
                return new Resultado(osm, candidatos);
            } catch (ViaCepService.CepException ignorado) {
                // segue para a busca por endereço
            }
        }

        // 2) Sem CEP utilizável: busca por endereço no ViaCEP.
        if (!osm.logradouro.isEmpty() && !osm.localidade.isEmpty() && osm.uf.length() == 2) {
            try {
                List<Endereco> achados =
                        ViaCepService.buscarPorEndereco(osm.uf, osm.localidade, osm.logradouro);
                if (achados.isEmpty()) {
                    String semTipo = semTipoDeLogradouro(osm.logradouro);
                    if (!semTipo.equals(osm.logradouro)) {
                        achados = ViaCepService.buscarPorEndereco(osm.uf, osm.localidade, semTipo);
                    }
                }
                candidatos = filtrarPorBairro(achados, osm.bairro);
            } catch (ViaCepService.CepException ignorado) {
                // fica sem candidatos; a tela usa o endereço do OSM e deixa o CEP em branco
            }
        }
        return new Resultado(osm, candidatos);
    }

    /**
     * Endereço -> {latitude, longitude}, tentando do mais preciso ao mais geral
     * (rua com número, rua sem número, bairro). No máximo 3 consultas ao Nominatim.
     * Devolve null se nada for encontrado.
     */
    public static double[] coordenadasDe(String logradouro, String numero, String bairro,
                                         String localidade, String uf)
            throws IOException, JSONException {
        double[] r = null;
        if (!logradouro.isEmpty()) {
            if (!numero.isEmpty()) {
                r = NominatimService.buscar(
                        juntar(logradouro + ", " + numero, bairro, localidade, uf, "Brasil"));
            }
            if (r == null) {
                r = NominatimService.buscar(juntar(logradouro, bairro, localidade, uf, "Brasil"));
            }
        }
        if (r == null && !localidade.isEmpty()) {
            r = NominatimService.buscar(juntar(bairro, localidade, uf, "Brasil"));
        }
        return r;
    }

    // ---------------------------------------------------------------- auxiliares

    private static String juntar(String... partes) {
        StringBuilder sb = new StringBuilder();
        for (String p : partes) {
            if (p == null || p.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(p.trim());
        }
        return sb.toString();
    }

    private static String semTipoDeLogradouro(String logradouro) {
        String minusculo = logradouro.toLowerCase(Locale.ROOT);
        for (String tipo : TIPOS_LOGRADOURO) {
            if (minusculo.startsWith(tipo + " ")) {
                return logradouro.substring(tipo.length() + 1).trim();
            }
        }
        return logradouro;
    }

    /** Se algum CEP é do mesmo bairro do OSM, fica só com esses (menos opções para escolher). */
    private static List<Endereco> filtrarPorBairro(List<Endereco> lista, String bairro) {
        if (bairro.isEmpty() || lista.size() <= 1) return lista;
        String alvo = normalizar(bairro);
        List<Endereco> mesmoBairro = new ArrayList<>();
        for (Endereco e : lista) {
            if (normalizar(e.getBairro()).equals(alvo)) mesmoBairro.add(e);
        }
        return mesmoBairro.isEmpty() ? lista : mesmoBairro;
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
