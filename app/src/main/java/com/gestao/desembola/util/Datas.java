package com.gestao.desembola.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;


public final class Datas {

    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private Datas() {}

    private static SimpleDateFormat fmt(String padrao) {
        SimpleDateFormat f = new SimpleDateFormat(padrao, BR);
        f.setLenient(false);
        return f;
    }

    public static String periodoAtual() {
        return fmt("yyyy-MM").format(new Date());
    }

    public static String formatarPeriodo(String periodo) {
        if (periodo == null || periodo.length() < 7) return "";
        return periodo.substring(5, 7) + "/" + periodo.substring(0, 4);
    }

    public static String somarMeses(String periodo, int meses) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(periodo.substring(0, 4)), Integer.parseInt(periodo.substring(5, 7)) - 1, 1);
        c.add(Calendar.MONTH, meses);
        return fmt("yyyy-MM").format(c.getTime());
    }

    public static String periodoDaData(String dataIso) {
        return dataIso.substring(0, 7);
    }

    public static String dataPadraoDoPeriodo(String periodo) {
        String hoje = hojeIso();
        return periodoDaData(hoje).equals(periodo) ? hoje : periodo + "-01";
    }

    public static String hojeIso() {
        return fmt("yyyy-MM-dd").format(new Date());
    }

    public static String isoDe(int ano, int mes0, int dia) {
        return String.format(Locale.US, "%04d-%02d-%02d", ano, mes0 + 1, dia);
    }

    public static String isoParaBr(String iso) {
        try {
            return fmt("dd/MM/yyyy").format(fmt("yyyy-MM-dd").parse(iso));
        } catch (ParseException | NullPointerException e) {
            return iso == null ? "" : iso;
        }
    }

    public static int[] partes(String iso) {
        return new int[]{
                Integer.parseInt(iso.substring(0, 4)),
                Integer.parseInt(iso.substring(5, 7)) - 1,
                Integer.parseInt(iso.substring(8, 10))
        };
    }

    public static String agoraBr() {
        return fmt("dd/MM/yyyy HH:mm").format(new Date());
    }

    public static String carimbo() {
        return fmt("yyyyMMdd_HHmmss").format(new Date());
    }
}
