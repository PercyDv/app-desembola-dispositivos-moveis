# 💸 Desembola

Aplicativo Android de **controle financeiro pessoal**: registre entradas e saídas, anexe comprovantes (foto ou vídeo), veja para onde o dinheiro está indo em um mapa e simule investimentos pelo CDI.

Desenvolvido em **Java**, com banco de dados local (**SQLite**) — os dados ficam somente no aparelho.

---

## ✨ Funcionalidades

| Recurso | Descrição |
|---|---|
| **Cadastro e login** | Conta local com e-mail e senha (mín. 6 caracteres). A senha é armazenada com hash SHA-256 e a sessão é mantida entre aberturas do app. |
| **Entradas** | Saldos e saldos extras, classificados como **Fixo** ou **Variável**. |
| **Saídas** | Gastos com descrição, valor, data, tipo (Fixo/Variável) e categoria. |
| **Resumo mensal** | Receita, gastos e valor restante do mês, com barra de consumo e percentual gasto. Navegação entre meses. |
| **Gastos por categoria** | Alimentação, Transporte, Moradia, Saúde, Educação, Lazer, Vestuário e Outros. |
| **Histórico** | Consulta de todos os meses anteriores. |
| **Comprovantes** | Anexe **foto** ou **vídeo** a qualquer lançamento e consulte tudo em uma tela própria, com filtros (Todos / Entradas / Saídas). |
| **Consulta de CEP** | Busca de endereço pelo CEP via [ViaCEP](https://viacep.com.br). |
| **Local do gasto** | Em cada saída, informe o local por **CEP** ou pela **localização atual (GPS)**. Opcionalmente, o app registra o local automaticamente ao salvar. |
| **Mapa de gastos** | Mapa (Leaflet + OpenStreetMap) com os gastos do mês, cor por categoria, troca de mês e botão "Onde estou?". Ao tocar no mapa, soma os gastos em um **raio de 1 km**. |
| **Simulação CDI** | Calcula o montante de aportes mensais com base em um % do CDI e um número de meses (sem impostos). |

---

## 🧰 Tecnologias

- **Linguagem:** Java 11
- **Plataforma:** Android (minSdk 24, targetSdk/compileSdk 37)
- **Build:** Gradle 9.6 + Android Gradle Plugin 9.5 (Kotlin DSL, *version catalog*)
- **Banco de dados:** SQLite via `SQLiteOpenHelper`
- **UI:** AppCompat, Material Components, ConstraintLayout
- **Mapa:** [Leaflet](https://leafletjs.com) 1.9.4 empacotado em `assets/` (sem CDN) e exibido em `WebView` (`androidx.webkit`)
- **APIs externas:**
  - [ViaCEP](https://viacep.com.br) — consulta de endereço por CEP
  - [Nominatim (OpenStreetMap)](https://nominatim.org) — geocodificação direta e reversa
  - Tiles do OpenStreetMap — imagens do mapa
- **Valores monetários:** `BigDecimal` em todos os cálculos

---

## 📁 Estrutura do projeto

```
Desembola/
├── app/
│   └── src/main/
│       ├── java/com/gestao/desembola/
│       │   ├── model/        # Entidades e enums (Gasto, Saldo, Consumo, Categoria, LocalGasto...)
│       │   ├── repository/   # Acesso ao SQLite (Usuario, Consumo, Comprovante, LocalGasto)
│       │   ├── service/      # Regras de negócio e integrações (Consumo, Cdi, ViaCep, Nominatim...)
│       │   ├── db/           # DatabaseHelper (criação e migração do banco)
│       │   ├── ui/           # Activities e adapters
│       │   └── util/         # Moeda, Datas, Sessao, Arquivos, Geo, Localizacao, Telas
│       ├── assets/mapa/      # mapa.html + Leaflet
│       ├── res/              # Layouts, menus, strings e temas (claro/escuro)
│       └── AndroidManifest.xml
├── gradle/libs.versions.toml # Versões das dependências
├── build.gradle.kts
├── settings.gradle.kts
└── INTEGRACAO_CEP_MAPA.md    # Detalhes da integração de CEP, GPS e mapa
```

### Arquitetura

O projeto segue uma divisão em camadas simples:

```
ui (Activities)  →  service (regras de negócio)  →  repository (SQL)  →  db (SQLite)
```

### Telas

| Activity | Função |
|---|---|
| `LoginActivity` | Login e cadastro |
| `MainActivity` | Resumo do mês e lista de lançamentos |
| `LancamentoActivity` | Criar/editar entrada ou saída, anexar comprovantes e informar o local |
| `ComprovantesActivity` | Galeria de comprovantes com filtros |
| `CepActivity` | Consulta de CEP |
| `MapaActivity` | Mapa de gastos |

---

## 🗄️ Banco de dados

Arquivo `desembola.db`, **versão 2**.

| Tabela | Conteúdo |
|---|---|
| `usuario` | Contas de usuário |
| `consumo` | Um registro por usuário e por mês (período) |
| `saldo` / `saldo_extra` | Entradas do mês |
| `gasto` | Saídas do mês |
| `comprovante` | Fotos e vídeos vinculados a lançamentos |
| `local_gasto` | Endereço e coordenadas de um gasto (1 por gasto) |
| `simulacao_cdi` | Histórico das simulações de CDI |

As tabelas filhas usam `ON DELETE CASCADE`. A migração da versão 1 para a 2 apenas acrescenta `local_gasto`, preservando os dados existentes.

---

## 🚀 Como executar

### Pré-requisitos

- [Android Studio](https://developer.android.com/studio) em versão recente, compatível com AGP 9.5
- JDK 17 ou superior (usado pelo Gradle)
- Emulador ou celular com Android 7.0 (API 24) ou superior
- Conexão com a internet (CEP, geocodificação e tiles do mapa)

### Passo a passo

```bash
# 1. Clone o repositório
git clone <url-do-repositorio>
cd Desembola

# 2. Compile e gere o APK de debug
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

Ou, pelo Android Studio:

1. **File → Open** e selecione a pasta do projeto.
2. Aguarde a sincronização do Gradle.
3. Escolha um dispositivo e clique em **Run ▶**.

O APK de debug é gerado em `app/build/outputs/apk/debug/`.

> 💡 No emulador, defina a posição em *Extended controls → Location* para testar o GPS e o mapa.

---

## 🔐 Permissões

| Permissão | Para quê |
|---|---|
| `CAMERA` | Fotografar ou filmar comprovantes |
| `INTERNET` | ViaCEP, Nominatim e tiles do mapa |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Registrar o local do gasto. Pedida em tempo de execução, e a posição é lida **uma única vez**, ao tocar no botão |

Câmera e GPS são opcionais: negar a permissão não impede o uso do restante do app. Falhas de rede também nunca impedem salvar um gasto.

---

## ⚠️ Antes de publicar

1. **Troque o e-mail** em `NominatimService.USER_AGENT`. A política do OpenStreetMap exige um *User-Agent* que identifique o app; sem isso o Nominatim pode bloquear as requisições.
2. **Tiles do OSM:** os servidores públicos são para uso leve. Para publicar na Play Store com muitos usuários, troque a URL do `L.tileLayer` em `assets/mapa/mapa.html` por um provedor de tiles baseado em OSM. A atribuição "© OpenStreetMap contributors" é obrigatória.
3. **Release com R8/minify:** mantenha as regras de `@JavascriptInterface` (já incluídas no `proguard-android-optimize.txt` padrão).
4. **Segurança de senha:** hoje o hash é SHA-256 simples, sem *salt*. Para uso real, considere um algoritmo próprio para senhas (bcrypt, scrypt ou PBKDF2 com salt).
5. **Arquivos locais:** o `local.properties` e as pastas `.gradle/`, `.idea/` e `build/` não devem ser versionados.

---

## 🧪 Roteiro de teste manual

1. **Migração do banco:** instale a versão antiga, crie lançamentos e comprovantes, instale a atual por cima e confirme que nada foi perdido.
2. **Consulta de CEP:** `01001000` (sucesso), `0100100` (aviso de formato), `99999999` (não encontrado) e modo avião (falha de conexão).
3. **Saída com CEP:** nova saída → *Buscar CEP* → conferir endereço e coordenadas aproximadas → salvar.
4. **Saída com GPS:** nova saída → *Usar minha localização* → conferir permissão, endereço, CEP e precisão → salvar.
5. **Mapa:** marcadores do mês, popup, toque para somar por raio, "Onde estou?" e troca de mês.
6. **Permissão negada:** lançamentos e mapa continuam funcionando sem localização.
7. **Exclusão:** apagar um gasto com local e confirmar que ele some do mapa.

---

## 📄 Licença e créditos

- Leaflet — licença BSD-2-Clause (veja `assets/mapa/LEAFLET-LICENSE.txt`)
- Dados de mapa © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)
- Endereços por [ViaCEP](https://viacep.com.br)

> Defina aqui a licença do seu projeto (por exemplo, MIT) e os autores.
