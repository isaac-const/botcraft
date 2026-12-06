# BotCraft Studio

Bot de WhatsApp que roda no celular de quem usa, com o número da própria pessoa. Na nuvem ficaria só a configuração (ainda não construída).

Não afiliado ao WhatsApp nem à Meta.

## Estrutura
- `app/`: app Android (Kotlin, Jetpack Compose, Material 3), interface da direção D do protótipo: boas-vindas e risco, conectar por código, início com estado e checklist, comandos, menu com prévia e arrastar seções, plano (valores ainda em aberto) e ajustes. Quatro temas: cobalto e verde, claro e escuro.
- `engine/`: motor do bot (Node 24 embutido com Baileys), usado pelo app.
- `prototipo/`: protótipo HTML da interface (referência de design).
- `spike/`: teste de viabilidade do Node com Baileys no Android.
- `tools/gerar-textos.cjs`: gera `strings.xml` a partir dos textos do protótipo.

## Como compilar
1. `spike/preparar.sh` baixa o libnode e instala o Baileys (o `engine/` aponta para os arquivos do `spike/`).
2. `./gradlew :app:assembleDebug`.
