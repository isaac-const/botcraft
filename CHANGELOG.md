# Changelog

## [0.4.0] - 2026-12-10
### Adicionado
- Tela **Grupos**: lista os grupos do número com busca, interruptor por grupo, "Desligar todos" e atualizar. Liga e desliga o bot em cada grupo sem digitar comando.
- Passo "Escolher os grupos" no checklist do início, e o cartão "Grupos ativos" mostra o número real e abre a tela.
### Alterado
- O APK leva só os arquivos do motor que o Node usa: 51,0 MB para 47,2 MB (arm64) e uns 13 MB a menos de armazenamento no celular.
- Ao desconectar o número, a lista e as escolhas de grupos são apagadas.

## [0.3.0] - 2026-12-06
### Adicionado
- `!sa`, `!fsa` e `!csa`: vídeo ou gif vira figurinha animada com o áudio embutido (formato do WhatsApp usado no zapbot). Conversão no próprio app: quadros em WebP, container animado montado à mão e áudio Opus em Ogg.

## [0.2.0] - 2026-12-06
### Adicionado
- Comandos: fs, cs, midia, traduzir, menu real, lembrar, sorteio, ship, roleta, dado, moeda, escolher, bola, saldo, diaria, ranking, apostar e termo.
- Aba "Todos" na tela de comandos.
- Em grupo o bot só responde onde o dono mandar `!ativar` (e `!desativar` para parar).
### Removido
- Comandos que agem sem ser chamados ou incomodam: XP, boas-vindas, antilink, aviso de aniversário, todos, adedanha, medidor, rei, duelo e alertas.

## [0.1.0] - 2026-12-06
- Primeira versão: conexão por código, figurinha (`!s`) e telas do app.
