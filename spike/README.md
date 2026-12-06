# Teste de viabilidade: Node + Baileys dentro de um app Android

Pergunta: dá para rodar o Baileys no próprio celular, em segundo plano? Sem conta de WhatsApp e sem pedir código de pareamento.

Como rodar: `./preparar.sh` (baixa o libnode e o Baileys) e `./gradlew assembleDebug`. O app abre uma tela com o botão "Ligar bot" e o log.

## Resultado (emulador x86_64, Android 15, 06/12/2026)

| Item | Resultado |
|---|---|
| Node 24.5.0 (fork capawesome do nodejs-mobile) inicia dentro do app | Sim |
| Baileys 7.1.0 carrega (exige Node 20 ou mais) | Sim |
| Conecta nos servidores e recebe o QR (sem conta) | Sim, em cerca de 2 s |
| Serviço em primeiro plano com tela apagada por 5 min | Sobreviveu |
| Doze profundo forçado (`deviceidle force-idle`) | Sobreviveu e a rede continuou |
| Memória do processo | cerca de 232 MB (RSS) |

## Ainda não testado
- Aparelho real (Xiaomi, Samsung e outros fecham apps em segundo plano por conta própria).
- Pareamento com código e uma sessão real (precisa de um número; risco de banimento).
- arm64 (compila, mas só rodei no x86_64).
- Tamanho: o libnode tem 150 MB por arquitetura sem stripar. O APK debug passa de 260 MB.
- Limites: o Node só inicia uma vez por processo. Parar o bot = reiniciar o processo.

## Teste em aparelho real (06/12/2026)
Pareamento por código, conexão e comando `s` (foto com legenda vira figurinha) funcionaram no celular do Isaac, com a bateria liberada. Dois ajustes foram necessários: o Android não tem `/tmp` (o Baileys baixa mídia lá, então `os.tmpdir` é trocado por uma pasta do app) e o WebP da figurinha é gerado pelo Android (sem o sharp). Ainda não medido: tempo em segundo plano por horas e o comportamento do fabricante do aparelho.
