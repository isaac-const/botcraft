# BotCraft Studio

Bot de WhatsApp que roda no celular de quem usa, com o número da própria pessoa. Na nuvem ficaria só a configuração (ainda não construída).

Não afiliado ao WhatsApp nem à Meta.

## Estrutura
- `app/`: app Android (Kotlin, Jetpack Compose, Material 3), interface da direção D do protótipo: boas-vindas e risco, conectar por código, início com estado e checklist, comandos, menu com prévia e arrastar seções, e ajustes (com o bloco de doação no topo), as quatro numa barra de baixo. Quatro temas: cobalto e verde, claro e escuro.
- `engine/`: motor do bot (Node 24 embutido com Baileys), usado pelo app.
- `prototipo/`: protótipo HTML da interface (referência de design).
- `spike/`: teste de viabilidade do Node com Baileys no Android.
- `logo/`: o logo do app (`botcraft-icone.svg`, versão escura e só a marca) e as alternativas que foram descartadas. `gerar_mistura.py` desenha o logo e `gerar_android.py` gera os vetores do ícone do app e da notificação a partir da mesma geometria.
- `tools/gerar-textos.cjs`: gera `strings.xml` a partir dos textos do protótipo.

## Apoio
O app é grátis, sem teste, limite ou assinatura. O bloco no topo dos Ajustes mostra a chave Pix (`CHAVE_PIX` em `app/src/main/java/studio/botcraft/ui/Apoiar.kt`) com botão de copiar.

## Conectar
Duas formas, em abas na tela Conectar: **Código** (digita o número e o código de 8 caracteres no WhatsApp do mesmo celular) e **QR** (para a conta que está em outro celular: o app mostra o QR do WhatsApp, que o Node renova em `estado.json`, e o outro aparelho escaneia em Aparelhos conectados). O QR é desenhado com a biblioteca zxing (só o gerador). A fonte do app é a Nunito (`licencas/Nunito-OFL.txt`).

## Grupos
Em conversa privada o bot sempre responde. Em grupo ele só responde onde o dono ligou, de dois jeitos: a tela **Grupos** do app (lista os grupos do número, com busca, interruptor por grupo, "Desligar todos" e atualizar) ou, dentro do grupo, `!ativar` e `!desativar`, que só valem se saírem do número do dono. A escolha fica em `work/dados.json` (`ativos`), e o Node publica a lista em `work/grupos.json`. Ao desconectar o número, a lista e as escolhas são apagadas.

## Como compilar
1. `spike/preparar.sh` baixa o libnode e instala o Baileys (o `engine/` aponta para os arquivos do `spike/`).
2. `./gradlew :app:assembleDebug`.
3. APK leve (só arm64, para celular): `./gradlew :app:assembleRelease -Pabi=arm64-v8a`. A tarefa `prepararMotor` copia `engine/assets` para o APK sem mapas, tipos, testes, docs e módulos que o Node não usa (sharp, protobufjs/dist), o que tira uns 4 MB do APK e 13 MB do armazenamento. O resto do peso é o `libnode.so` (cerca de 40 MB compactado), que só encolhe com um Node compilado sem ICU completo.
