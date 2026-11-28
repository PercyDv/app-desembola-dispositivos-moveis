# Desembola: CEP, localização e mapa de gastos

## O que foi adicionado

| Onde | O quê |
|---|---|
| Menu da tela principal | **Mapa de gastos** (ícone na barra) e **Consulta de CEP** (menu ⋮) |
| Lançamento de **saída** | Seção opcional **"Local do gasto"**: buscar por CEP ou **usar minha localização** |
| Banco | Tabela nova `local_gasto` (1 linha por gasto, `ON DELETE CASCADE`) |

A tela principal, o login, as entradas e os comprovantes continuam iguais.

## Fluxos

- **CEP → endereço → coordenadas:** ViaCEP preenche rua/bairro/cidade/UF; o Nominatim acha a posição.
- **GPS → endereço → CEP:** posição única → Nominatim `/reverse` → ViaCEP confirma o CEP
  (ou busca por endereço; se a rua tiver vários CEPs, o usuário escolhe).
- **Mapa:** gastos do mês com local, cor por categoria, setas de mês, toque no mapa soma os
  gastos num raio de 1 km (soma feita em `BigDecimal` no Java), botão "Onde estou?".
- As coordenadas do **GPS** são preferidas às do CEP. Falha de rede nunca impede salvar o gasto.

## Mudanças em arquivos existentes (só acréscimos, exceto o item 1)

1. `DatabaseHelper`: versão 1→2. **O `onUpgrade` antigo apagava todas as tabelas.** Agora a migração
   só acrescenta `local_gasto`; os dados dos usuários são preservados.
2. `MainActivity`: 2 `else if` no menu. `LancamentoActivity`: 4 linhas (cria/salva o formulário de local).
3. `AndroidManifest`, `menu_main.xml`, `strings.xml`, `activity_lancamento.xml` (um `<include>`),
   `build.gradle.kts`/`libs.versions.toml` (+ `androidx.webkit`).

## ⚠️ Faça antes de publicar

1. **Troque o e-mail** em `NominatimService.USER_AGENT`. A política do OpenStreetMap exige um
   User-Agent que identifique o app; sem isso o Nominatim pode bloquear.
2. Os tiles públicos do OSM são para uso leve (aula/trabalho). Para publicar na Play Store com muitos
   usuários, troque a URL do `L.tileLayer` em `assets/mapa/mapa.html` por um provedor de tiles baseado
   em OSM. A atribuição "© OpenStreetMap contributors" é obrigatória nos dois casos.
3. Se usar **R8/minify** no release, mantenha `@JavascriptInterface` (a regra já vem no
   `proguard-android-optimize.txt` padrão do AGP).

## Roteiro de teste (no emulador/celular)

1. **Regressão do banco:** instale a versão ANTIGA, crie lançamentos e comprovantes, instale esta por
   cima e confirme que tudo continua lá.
2. Menu ⋮ → Consulta de CEP: `01001000` (sucesso), `0100100` (aviso no campo), `99999999`
   (não encontrado), modo avião (falha de conexão).
3. Nova saída → "Buscar CEP" → conferir endereço e "Coordenadas: … (aproximadas pelo endereço)" → Salvar.
4. Nova saída → "Usar minha localização" → conferir permissão, endereço, CEP e precisão → Salvar.
   No emulador defina a posição em *Extended controls → Location*.
5. Ícone de mapa na barra: marcadores do mês, popup, toque no mapa (raio), "Onde estou?", trocar de mês.
6. Negar a permissão de localização: o lançamento e o mapa continuam funcionando.
7. Excluir um gasto com local e confirmar que ele some do mapa.

## Estrutura nova

```
model/       Endereco, LocalGasto, PontoMapa
service/     ViaCepService, NominatimService, GeocodificacaoService, LocalGastoService
repository/  LocalGastoRepository
util/        Geo (Haversine), Localizacao (permissão + posição única)
ui/          CepActivity, MapaActivity, LocalGastoFormulario
assets/mapa/ mapa.html + Leaflet 1.9.4 (empacotado, sem CDN)
```
