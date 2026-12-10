<p align="center"><img src="docs/imagens/icone.png" alt="BotCraft Studio" width="120"></p>

# BotCraft Studio

Um bot de WhatsApp que roda **dentro do seu celular**, com o seu próprio número. Você instala o app, conecta o número e escolhe quais comandos e em quais grupos o bot responde. Não existe servidor nem conta: a sessão, as mensagens e as mídias ficam só no aparelho.

<p align="center">
  <img src="docs/imagens/inicio.png" width="16%" alt="Início">
  <img src="docs/imagens/comandos.png" width="16%" alt="Comandos">
  <img src="docs/imagens/menu.png" width="16%" alt="Menu">
  <img src="docs/imagens/grupos.png" width="16%" alt="Grupos">
  <img src="docs/imagens/prank.png" width="16%" alt="Prank">
  <img src="docs/imagens/ajustes.png" width="16%" alt="Ajustes">
</p>

> Não é afiliado ao WhatsApp nem à Meta. O app usa uma conexão não oficial (a biblioteca Baileys), e o WhatsApp pode bloquear números que usam esse tipo de conexão. Use por sua conta e risco.

## O que ele faz
- **Figurinhas**: `!s` (mantém a proporção), `!fs` (amassa até 1:1), `!cs` (corta até 1:1) e `!midia` (devolve a figurinha como imagem). Com `!sa`, `!fsa` e `!csa`, um vídeo ou gif vira figurinha animada com o som do vídeo (até 10 segundos). Todas saem com o pacote "BotCraft" e o autor `github.com/isaac-const/botcraft`.
- **Diversão**: `!sorteio`, `!ship`, `!roleta`, `!dado`, `!moeda`, `!escolher`, `!bola`.
- **Jogos**: `!saldo`, `!diaria`, `!ranking`, `!apostar` e `!termo`.
- **Grupo**: `!menu` (a mensagem de abertura e as seções são suas), `!lembrar` e `!traduzir`.
- **Mídia**: `!dl link` baixa o vídeo de um link do YouTube, TikTok, X, Reddit ou Instagram (Instagram só posts públicos; no Reddit o celular junta vídeo e áudio; até 90 MB; acima de uns 15 MB vai como documento). `!t` transcreve em texto o áudio que você marcar, no próprio celular, com o Whisper (na primeira vez baixa o modelo de voz, de cerca de 190 MB; um áudio de 30 s leva algum tempo no celular).

## O app
- **Início**: o estado do bot (ligado, conectando, pausado, sessão expirada), com botões para pausar e para reiniciar, quantos comandos e grupos estão ativos, os últimos usos e um passo a passo do que falta configurar.
- **Comandos**: liga e desliga cada comando ou o pacote inteiro, com busca, filtros e visão em lista ou grade.
- **Menu**: monta o `!menu` com uma prévia ao vivo: prefixo (`!`, `.` ou `/`), mensagem de abertura e ordem das seções, arrastando.
- **Grupos**: o bot sempre responde em conversa privada, mas em grupo só onde você ligar. Você liga pela tela Grupos (lista os grupos do número, com busca, interruptor por grupo e "Desligar todos") ou escrevendo `!ativar` e `!desativar` dentro do grupo. Esses dois só valem se saírem do número do dono.
- **Prank**: o bot responde num grupo ou no privado citando uma frase que a pessoa escolhida nunca escreveu. Você escolhe o grupo (ou a conversa privada) e a pessoa (os nomes vêm do que cada um já escreveu; no privado também dá para digitar o número), escreve a frase falsa e a sua resposta, vê a prévia e confirma o envio.
- **Conectar**: por **código** (digita o número e o código de 8 caracteres no WhatsApp do mesmo celular) ou por **QR** (para a conta que está em outro celular).
- **Ajustes**: tema (sistema, claro ou escuro), cor, tamanho do texto, densidade, idiomas, silêncio, bateria e o bloco de apoio com a chave Pix.

## Atualizações
O app consulta os [releases do GitHub](https://github.com/isaac-const/botcraft/releases) uma vez por dia, ao ser aberto. Quando há versão nova, a tela Início mostra um cartão com as novidades e o botão para baixar o APK. Em Ajustes, "Verificar atualizações" faz a consulta na hora. Para publicar uma versão: tag `vX.Y.Z` e um release com o APK arm64 anexado.

## Idiomas
O app e o bot falam **português, inglês, espanhol, francês, hindi, árabe, indonésio, russo, alemão e italiano** (o árabe com a tela espelhada, da direita para a esquerda). São duas escolhas separadas em Ajustes: o idioma do app (Personalizar) e o idioma das respostas do bot (Bot), que por padrão acompanha o app. O `!t` transcreve no idioma do bot, e o `!termo` tem palavras em português, inglês e espanhol (os outros idiomas usam a lista inglesa). Os apelidos dos comandos valem em todos os idiomas ao mesmo tempo: `!sorteio` e `!raffle` fazem a mesma coisa. Para acrescentar um idioma, copie `tools/i18n/en.json`, traduza e rode `node tools/gerar-textos.cjs`.

## Privacidade e apoio
Nada sai do aparelho: não há nuvem, conta nem cadastro. O BotCraft é grátis, sem anúncio, limite ou assinatura. Se ele te ajudou, o bloco no topo dos Ajustes tem a chave Pix com botão de copiar e um botão para o [Buy Me a Coffee](https://buymeacoffee.com/botcraft), que aceita cartão de qualquer país (`CHAVE_PIX` e `LINK_BMC` em `app/src/main/java/studio/botcraft/ui/Apoiar.kt`).

## Como funciona por dentro
O app é nativo (Kotlin, Jetpack Compose, Material 3). Um serviço em primeiro plano hospeda o motor do bot: Node 24 embutido (nodejs-mobile) rodando o [Baileys](https://github.com/WhiskeySockets/Baileys). O app e o Node conversam por arquivos na pasta `work` do aparelho (`cfg.json`, `estado.json`, `grupos.json`, `dados.json` e pedidos como `pair.txt` e `qr.txt`). As imagens e vídeos viram WebP no lado Kotlin (`Figurinhas.kt`, `VideoFigurinha.kt`), e o Node só envia.

```
app/        app Android (interface, serviço, conversão de figurinhas)
engine/     motor do bot (Node + Baileys) e os comandos
prototipo/  protótipo HTML da interface (referência de design)
spike/      teste de viabilidade do Node com Baileys no Android
logo/       o logo e os scripts que desenham os ícones
tools/      textos de cada idioma (tools/i18n) e o gerador de strings.xml
```

## Como compilar
1. `spike/preparar.sh` baixa o libnode e instala o Baileys (o `engine/` aponta para os arquivos do `spike/`).
2. `./gradlew :app:assembleDebug` gera o APK de teste, com as duas arquiteturas (cerca de 330 MB).
3. `./gradlew :app:assembleRelease -Pabi=arm64-v8a` gera o APK leve para celular (cerca de 47 MB). A tarefa `prepararMotor` copia `engine/assets` sem mapas, tipos, testes, documentação e módulos que o Node não usa. O resto do peso é o `libnode.so`.

Requisitos: Android 11 ou mais novo (minSdk 30) e, para compilar, JDK 17 e o SDK do Android.

## Licenças
A fonte Nunito é da licença OFL (`licencas/Nunito-OFL.txt`). A conversão do QR usa a biblioteca zxing, só para desenhar o código.
