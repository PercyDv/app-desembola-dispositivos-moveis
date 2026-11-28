package com.gestao.desembola.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class Moeda {

    public static final Locale BR = Locale.forLanguageTag("pt-BR");

    private Moeda() {}

    public static String formatar(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        return NumberFormat.getCurrencyInstance(BR).format(valor);
    }

    public static String percentual(BigDecimal valor) {
        return String.format(BR, "%.1f%%", valor == null ? 0.0 : valor.doubleValue());
    }


    public static BigDecimal ler(String texto) {
        if (texto == null) return null;
        String raw = texto.trim().replace("R$", "").replace(" ", "");
        if (raw.contains(",")) raw = raw.replace(".", "").replace(",", ".");
        try {
            BigDecimal valor = new BigDecimal(raw).setScale(2, RoundingMode.HALF_UP);
            return valor.compareTo(BigDecimal.ZERO) > 0 ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String paraCampo(BigDecimal valor) {
        return valor == null ? "" : valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace(".", ",");
    }
}
