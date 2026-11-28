package com.gestao.desembola.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "desembola.db";
    private static final int VERSAO_BANCO = 2;

    public static final String T_USUARIO = "usuario";
    public static final String T_CONSUMO = "consumo";
    public static final String T_SALDO = "saldo";
    public static final String T_SALDO_EXTRA = "saldo_extra";
    public static final String T_GASTO = "gasto";
    public static final String T_SIMULACAO = "simulacao_cdi";
    public static final String T_COMPROVANTE = "comprovante";
    public static final String T_LOCAL_GASTO = "local_gasto";

    public static final String COL_ID_USUARIO = "id_usuario";
    public static final String COL_ID_CONSUMO = "id_consumo";
    public static final String COL_DESCRICAO = "descricao";
    public static final String COL_VALOR = "valor";
    public static final String COL_TIPO = "tipo";

    public static final String COL_NOME = "nome";
    public static final String COL_EMAIL = "email";
    public static final String COL_SENHA = "senha";
    public static final String COL_CRIADO_EM = "criado_em";

    public static final String COL_PERIODO = "periodo";

    public static final String COL_ID_SALDO = "id_saldo";
    public static final String COL_ID_SALDO_EXTRA = "id_saldo_extra";
    public static final String COL_ID_GASTO = "id_gasto";
    public static final String COL_DATA_GASTO = "data_gasto";
    public static final String COL_CATEGORIA = "categoria";

    public static final String COL_ID_SIMULACAO = "id_simulacao";
    public static final String COL_APORTE = "aporte_mensal";
    public static final String COL_PERCENTUAL = "percentual_cdi";
    public static final String COL_MESES = "meses";
    public static final String COL_RESULTADO = "resultado";
    public static final String COL_SIMULADO_EM = "simulado_em";

    public static final String COL_ID = "id";
    public static final String COL_NATUREZA = "natureza";
    public static final String COL_ORIGEM = "origem";
    public static final String COL_ID_LANCAMENTO = "id_lancamento";
    public static final String COL_CAMINHO = "caminho";
    public static final String COL_DATA_CRIACAO = "data_criacao";

    // local_gasto (versão 2 do banco)
    public static final String COL_CEP = "cep";
    public static final String COL_LOGRADOURO = "logradouro";
    public static final String COL_NUMERO = "numero";
    public static final String COL_BAIRRO = "bairro";
    public static final String COL_LOCALIDADE = "localidade";
    public static final String COL_UF = "uf";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_ORIGEM_COORD = "origem_coord";

    private static final String SQL_USUARIO =
            "CREATE TABLE " + T_USUARIO + " (" +
                    COL_ID_USUARIO + " TEXT PRIMARY KEY, " +
                    COL_NOME + " TEXT NOT NULL, " +
                    COL_EMAIL + " TEXT NOT NULL UNIQUE, " +
                    COL_SENHA + " TEXT NOT NULL, " +
                    COL_CRIADO_EM + " TEXT NOT NULL)";

    private static final String SQL_CONSUMO =
            "CREATE TABLE " + T_CONSUMO + " (" +
                    COL_ID_CONSUMO + " TEXT PRIMARY KEY, " +
                    COL_ID_USUARIO + " TEXT NOT NULL REFERENCES " + T_USUARIO + "(" + COL_ID_USUARIO + ") ON DELETE CASCADE, " +
                    COL_PERIODO + " TEXT NOT NULL, " +
                    "UNIQUE (" + COL_ID_USUARIO + ", " + COL_PERIODO + "))";

    private static final String SQL_SALDO =
            "CREATE TABLE " + T_SALDO + " (" +
                    COL_ID_SALDO + " TEXT PRIMARY KEY, " +
                    COL_ID_CONSUMO + " TEXT NOT NULL REFERENCES " + T_CONSUMO + "(" + COL_ID_CONSUMO + ") ON DELETE CASCADE, " +
                    COL_DESCRICAO + " TEXT NOT NULL, " +
                    COL_VALOR + " TEXT NOT NULL, " +
                    COL_TIPO + " TEXT NOT NULL CHECK (" + COL_TIPO + " IN ('FIXO','VARIAVEL')))";

    private static final String SQL_SALDO_EXTRA =
            "CREATE TABLE " + T_SALDO_EXTRA + " (" +
                    COL_ID_SALDO_EXTRA + " TEXT PRIMARY KEY, " +
                    COL_ID_CONSUMO + " TEXT NOT NULL REFERENCES " + T_CONSUMO + "(" + COL_ID_CONSUMO + ") ON DELETE CASCADE, " +
                    COL_DESCRICAO + " TEXT NOT NULL, " +
                    COL_VALOR + " TEXT NOT NULL, " +
                    COL_TIPO + " TEXT NOT NULL CHECK (" + COL_TIPO + " IN ('FIXO','VARIAVEL')))";

    private static final String SQL_GASTO =
            "CREATE TABLE " + T_GASTO + " (" +
                    COL_ID_GASTO + " TEXT PRIMARY KEY, " +
                    COL_ID_CONSUMO + " TEXT NOT NULL REFERENCES " + T_CONSUMO + "(" + COL_ID_CONSUMO + ") ON DELETE CASCADE, " +
                    COL_DESCRICAO + " TEXT NOT NULL, " +
                    COL_VALOR + " TEXT NOT NULL, " +
                    COL_DATA_GASTO + " TEXT NOT NULL, " +       // yyyy-MM-dd
                    COL_CATEGORIA + " TEXT NOT NULL, " +
                    COL_TIPO + " TEXT NOT NULL CHECK (" + COL_TIPO + " IN ('FIXO','VARIAVEL')))";

    private static final String SQL_SIMULACAO =
            "CREATE TABLE " + T_SIMULACAO + " (" +
                    COL_ID_SIMULACAO + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_ID_USUARIO + " TEXT NOT NULL REFERENCES " + T_USUARIO + "(" + COL_ID_USUARIO + ") ON DELETE CASCADE, " +
                    COL_APORTE + " TEXT NOT NULL, " +
                    COL_PERCENTUAL + " TEXT NOT NULL, " +
                    COL_MESES + " INTEGER NOT NULL, " +
                    COL_RESULTADO + " TEXT NOT NULL, " +
                    COL_SIMULADO_EM + " TEXT NOT NULL)";

    private static final String SQL_COMPROVANTE =
            "CREATE TABLE " + T_COMPROVANTE + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_ID_USUARIO + " TEXT NOT NULL REFERENCES " + T_USUARIO + "(" + COL_ID_USUARIO + ") ON DELETE CASCADE, " +
                    COL_TIPO + " TEXT NOT NULL, " +              // FOTO | VIDEO
                    COL_NATUREZA + " TEXT NOT NULL, " +          // ENTRADA | SAIDA
                    COL_ORIGEM + " TEXT NOT NULL, " +            // SALDO | SALDO_EXTRA | GASTO
                    COL_ID_LANCAMENTO + " TEXT NOT NULL, " +     // id da linha em saldo/saldo_extra/gasto
                    COL_CAMINHO + " TEXT NOT NULL, " +
                    COL_DESCRICAO + " TEXT, " +
                    COL_DATA_CRIACAO + " TEXT NOT NULL)";

    // Local onde o gasto foi feito (opcional). Tabela separada: 'gasto' não é alterada.
    // ON DELETE CASCADE: excluir um gasto pelo fluxo atual apaga o local junto.
    private static final String SQL_LOCAL_GASTO =
            "CREATE TABLE " + T_LOCAL_GASTO + " (" +
                    COL_ID_GASTO + " TEXT PRIMARY KEY REFERENCES " + T_GASTO + "(" + COL_ID_GASTO + ") ON DELETE CASCADE, " +
                    COL_CEP + " TEXT, " +
                    COL_LOGRADOURO + " TEXT, " +
                    COL_NUMERO + " TEXT, " +
                    COL_BAIRRO + " TEXT, " +
                    COL_LOCALIDADE + " TEXT, " +
                    COL_UF + " TEXT, " +
                    COL_LATITUDE + " REAL CHECK (" + COL_LATITUDE + " BETWEEN -90 AND 90), " +
                    COL_LONGITUDE + " REAL CHECK (" + COL_LONGITUDE + " BETWEEN -180 AND 180), " +
                    COL_ORIGEM_COORD + " TEXT CHECK (" + COL_ORIGEM_COORD + " IN ('GPS','CEP')))";

    private static DatabaseHelper instancia;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instancia == null) instancia = new DatabaseHelper(context.getApplicationContext());
        return instancia;
    }

    private DatabaseHelper(Context context) {
        super(context, NOME_BANCO, null, VERSAO_BANCO);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_USUARIO);
        db.execSQL(SQL_CONSUMO);
        db.execSQL(SQL_SALDO);
        db.execSQL(SQL_SALDO_EXTRA);
        db.execSQL(SQL_GASTO);
        db.execSQL(SQL_SIMULACAO);
        db.execSQL(SQL_COMPROVANTE);
        db.execSQL("CREATE INDEX idx_comprovante_lancamento ON " + T_COMPROVANTE +
                " (" + COL_ORIGEM + ", " + COL_ID_LANCAMENTO + ")");
        db.execSQL(SQL_LOCAL_GASTO);
    }
    /**
     * Migração incremental: só ACRESCENTA. Nunca apaga dados do usuário.
     * (A versão anterior fazia DROP de todas as tabelas a cada mudança de versão.)
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int versaoAntiga, int versaoNova) {
        if (versaoAntiga < 2) {
            db.execSQL(SQL_LOCAL_GASTO);
        }
        // futuras versões: if (versaoAntiga < 3) { ... }
    }
}
