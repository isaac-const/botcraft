# Changelog

## [0.19.0] - 2026-12-12
### Adicionado
- `!ping`: mostra em quantos milissegundos o bot respondeu e há quanto tempo está no ar.
- Reação de andamento: nas figurinhas (`!s`, `!fs`, `!cs`, `!sa`, `!fsa`, `!csa`), `!midia`, `!dl`, `!t` e `!roleta` o bot reage à sua mensagem com ⏳ ao começar, ✅ quando termina e ❌ se não deu certo.
### Alterado
- Figurinha de vídeo (`!sa`, `!fsa`, `!csa`) bem mais rápida: o vídeo agora é lido em sequência por um decodificador só (antes cada quadro abria um decodificador novo), o áudio é preparado ao mesmo tempo que os quadros e os dois arquivos sobem juntos para o WhatsApp. Num vídeo de 8 s com som, o tempo no emulador caiu de 16 s para 6 s.
- Vídeos e imagens têm filas separadas: uma figurinha de vídeo demorada não segura mais o `!s` de quem pediu depois.
- `!dl` baixa o vídeo do YouTube em 4 partes ao mesmo tempo, e o Reddit baixa vídeo e áudio juntos.
- O bot confere o resultado da figurinha a cada 0,1 s (antes 0,25 s), então responde um pouco antes.

## [0.18.0] - 2026-12-11
### Adicionado
- Administração de grupo: `!banir`, `!promover` e `!rebaixar` (marque a pessoa ou responda a mensagem dela), `!advertir` (na terceira advertência a pessoa é removida) e `!perdoar`. O bot precisa ser admin do grupo.
- `!regras`: mostra as regras do grupo; admins definem com `!regras texto`.
- `!fantasmas 7`: lista quem não manda mensagem há 7 dias (ou o número que você escolher). Só conta desde que o bot foi ligado no grupo.
- `!topativos`: ranking de quem mais fala no grupo, com nível.
- `!velha @pessoa`: jogo da velha entre duas pessoas, com aposta opcional de moedas (`!velha @pessoa 50`, depois `!velha 1` a `!velha 9`). Jogo parado devolve as moedas.
- `!transferir @pessoa 100` envia moedas e `!roubar @pessoa` tenta roubar (40% de chance, multa se falhar, espera de 30 minutos).
- Textos novos nos 10 idiomas.

## [0.17.0] - 2026-12-10
### Adicionado
- `!blackjack`: partida contra a banca com as moedas do grupo. `!blackjack 50` (ou `tudo`) começa, e depois `!pedir`, `!parar` ou `!dobrar`. Blackjack paga 3 para 2, empate devolve a aposta e a partida fica salva (30 minutos sem jogar devolvem a aposta).
- `!roleta Ana, Bia, Caio`: o app desenha uma roleta girando e parando no sorteado, enviada como figurinha animada, e o bot diz onde ela parou. Aceita de 2 a 12 opções.
- `!aleatorio`: escolhe uma pessoa do grupo ao acaso (o que a antiga `!roleta` fazia, sem o desafio).
- Aviso de chamadas repetidas: se dois comandos ficarem com o mesmo nome, a tela Comandos mostra um aviso, marca os comandos e a folha de edição não deixa colocar um apelido que já é de outro.
### Removido
- `!bola` e `!escolher` (o `!sorteio` continua sorteando entre opções).
### Alterado
- `!roleta` deixou de sortear quem paga o mico: agora é a roleta com as suas opções.

## [0.16.1] - 2026-12-10
### Corrigido
- `!sa`, `!fsa` e `!csa` respondiam "Não consegui converter esse vídeo" em vídeos pesados de 30 s: o app refazia a leitura de todos os quadros a cada degrau de qualidade e passava dos 5 minutos que o bot espera. Agora ele mede o tamanho de 8 quadros, começa no degrau certo e lê os quadros uma vez só (um vídeo pesado de 30 s caiu de 161 s para 33 s no emulador). Depois de 2 minutos de conversão ele passa a encurtar o vídeo, e o bot espera até 8 minutos.
- Quando a conversão falha, a resposta agora diz o motivo entre parênteses, para dar para diagnosticar.
- Menos memória na conversão do áudio de figurinhas longas.

## [0.16.0] - 2026-12-10
### Adicionado
- Moderação de grupo, um pacote novo de comandos só para admin: `!boasvindas` e `!despedida` (ligam e desligam a mensagem de quem entra e de quem sai; texto próprio com `@nome` e `@grupo`), `!antilink` (apaga links de quem não é admin), `!bloquear` e `!desbloquear` (palavras que o bot apaga; sem texto, lista as bloqueadas) e `!todos` (marca todo mundo). Para apagar mensagens o número do bot precisa ser admin do grupo; se não for, o bot avisa.
- Aviso de versão nova em segundo plano: uma checagem por dia, mesmo com o bot desligado, e uma notificação "Nova versão X" que abre a tela Novidades. Dá para desligar em Ajustes.
### Alterado
- O release passa a ser assinado com uma chave própria, guardada fora do repositório. Quem instalou a 0.15.0 ou antes (chave de teste) precisa desinstalar e instalar de novo uma única vez; as próximas atualizações entram por cima.

## [0.15.0] - 2026-12-10
### Adicionado
- Instalação da atualização direto pelo app: o botão "Atualizar agora" baixa o APK com barra de progresso, tamanho e velocidade, e abre a confirmação de instalação do Android. Na primeira vez o Android pede para liberar "Instalar apps desconhecidos" para o BotCraft; ao voltar, o download começa sozinho. Dá para cancelar, e há "Abrir no GitHub" se o download falhar.
- Tela "Novidades das versões" (Ajustes e botão "Ver novidades" no aviso de atualização): histórico dos releases do GitHub, versão por versão, em seções Novidades, Melhorias, Correções e Avisos, com a versão instalada marcada. Fica guardado para abrir sem internet.
- Prank: busca por nome ou número, avatar com a inicial e a opção "Usar o número ..." para digitar um número direto na busca.
### Corrigido
- Prank, conversa privada: a lista ficava quase vazia porque só mostrava quem tinha escrito depois do bot ligar. Agora ela usa os contatos e as conversas do WhatsApp (sincronizados ao conectar, no máximo uma vez por dia), junta o mesmo contato que aparece com número e com ID interno, e mostra o nome da agenda quando existe.
- Os releases passam a seguir o formato de seções que a tela Novidades lê; os antigos foram padronizados.

## [0.14.1] - 2026-12-10
### Corrigido
- Ao sair do app e voltar, a tela dizia "Bot desligado" com o bot ainda conectado, e o botão de ligar parecia não fazer nada. O app agora lê o estado real do bot e mostra "Conectando" na hora em que você liga.
- A notificação ficava dizendo que o bot estava ligado mesmo com ele desligado. Agora ela acompanha o estado real (Conectado, Conectando, Reconectando, Desconectado) e some sozinha quando o bot está desligado.
### Alterado
- O texto da notificação deixou de ser "Respondendo no WhatsApp" e passou a mostrar só o estado, como "Conectado".

## [0.14.0] - 2026-12-10
### Alterado
- As figurinhas animadas com som (`!sa`, `!fsa`, `!csa`) agora têm até 30 segundos, como no ZapBot Studio (antes eram 10). Para caber em 600 KB, o app baixa a qualidade e os quadros por segundo antes de encurtar o vídeo: vídeos simples saem fluidos, vídeos pesados saem com poucos quadros por segundo.
- O bot espera até 5 minutos pela conversão (antes 2), porque vídeos de 30 s demoram mais em celulares lentos.

## [0.13.0] - 2026-12-10
### Adicionado
- Botão "Reiniciar bot" na Início: fecha e abre o app de novo com o motor do zero (resolve bot travado sem precisar fechar o app à mão).
### Corrigido
- Ao gerar o código (ou QR) de conexão, a notificação dizia que o bot estava ligado e respondendo. Agora ela diz "Conectando ao WhatsApp" até o pareamento terminar, e some se você cancelar. Com o bot pausado ela diz "BotCraft pausado".
- Telas com campo de texto não subiam com o teclado e o campo ficava escondido. Agora o conteúdo sobe junto com o teclado e a barra de baixo sai da frente enquanto ele está aberto.

## [0.12.0] - 2026-12-10
### Adicionado
- `!dl` agora baixa de Instagram (reels e vídeos públicos) e de Reddit (vídeos e GIFs). No Reddit o vídeo e o áudio vêm separados, e o celular junta os dois num MP4 só, sem recodificar.
- Mensagens novas para post sem vídeo, link não encontrado e post privado do Instagram, nos dez idiomas.
### Observações
- Instagram: só posts públicos e depende da página de incorporação do site, que pode mudar. Stories e contas privadas não funcionam.

## [0.11.1] - 2026-12-10
### Alterado
- O `!menu` mostra cada comando entre crases (`!s`) seguido de uma descrição curta depois de um traço, no idioma do bot. A prévia do app segue o mesmo formato.

## [0.11.0] - 2026-12-10
### Adicionado
- Verificação diária de atualização pelos releases do GitHub (ao abrir o app). Se houver versão nova, a Início mostra um cartão com o número, as novidades e o botão "Baixar atualização" (ou "Ignorar").
- Botão "Verificar atualizações" nos Ajustes, que mostra se você está na versão mais recente.
- O `!menu` termina com "Feito com o BotCraft Studio" e o link do GitHub (também na prévia).
- Link do GitHub em Ajustes > Sobre.
### Alterado
- Ajustes sem títulos de seção nem linhas separadoras: uma lista só, com o idioma do app logo na primeira tela.

## [0.10.0] - 2026-12-10
### Adicionado
- Dez idiomas no app e no bot: português, inglês, espanhol, francês, hindi, árabe (com layout da direita para a esquerda), indonésio, russo, alemão e italiano. Escolha separada para o app (Personalizar) e para as respostas do bot (Bot).
- Os apelidos dos comandos de todos os idiomas funcionam juntos (`!sorteio`, `!raffle`, `!tirage`...), e o `!menu` mostra o apelido do idioma do bot.
- `!ativar` e `!desativar` também aceitam as palavras dos outros idiomas.
- `!t` transcreve no idioma do bot; `!termo` ganhou listas de palavras em inglês e espanhol.
### Alterado
- O idioma padrão do Android passou a ser o inglês: quem usa um idioma sem tradução vê o app em inglês. Os textos agora vêm de `tools/i18n/<idioma>.json`.

## [0.9.2] - 2026-12-10
### Adicionado
- Botão "Apoiar no Buy Me a Coffee" no bloco de apoio dos Ajustes, para quem está fora do Brasil e não usa Pix.

## [0.9.1] - 2026-12-10
### Adicionado
- Prank também na conversa privada: "Conversa privada" na lista de conversas, com a lista de quem já falou com o número no privado ou um número digitado (DDD + número).
### Alterado
- `!t` agora usa o Whisper (modelo small quantizado, cerca de 190 MB, baixado na primeira vez) em vez do Vosk, que errava muito. O modelo só ocupa memória enquanto transcreve.
- `!t` não manda mais mensagem avisando que está baixando o modelo; só a reação de relógio.
### Removido
- A configuração "Figurinhas por dia, por pessoa" e o limite diário no motor: as figurinhas não têm mais limite.

## [0.9.0] - 2026-12-10
### Adicionado
- `!dl`: baixa o vídeo de um link do YouTube, TikTok ou X e manda no chat. Sem yt-dlp (não roda no Android): YouTube pelo youtubei.js, TikTok e X por APIs públicas. Instagram e Reddit ficam de fora por falta de fonte confiável.
- `!t`: transcreve o áudio marcado no próprio celular, com o Vosk em português. O modelo (cerca de 30 MB) é baixado na primeira vez.
- Tela Prank (cartão no Início): o bot responde num grupo citando uma frase que a pessoa escolhida nunca escreveu. Escolhe grupo e pessoa, escreve a frase e a resposta, vê a prévia e confirma. Os nomes vêm do que cada um já escreveu nos grupos.
- Registro do motor em arquivo (`botcraft-log.txt`, pasta externa do app) para achar o motivo de falhas no celular.
### Corrigido
- `!sa`, `!fsa` e `!csa`: o áudio saía sem som. O Ogg gerado pelo MediaMuxer do Android não tinha a marca de fim de arquivo; agora o Ogg/Opus é montado à mão no mesmo formato do ffmpeg. Falta confirmar no WhatsApp real.
### Removido
- A chave Pix em texto nos Ajustes: o bloco fica só com o botão de copiar.

## [0.8.5] - 2026-12-10
### Removido
- A ideia de nuvem saiu do app: as boas-vindas, Ajustes e os textos de privacidade e de apagar agora dizem que tudo fica só no aparelho. Saíram a linha "Na nuvem" e "Sincronizar configuração".

## [0.8.4] - 2026-12-10
### Adicionado
- As figurinhas saem com o pacote "BotCraft" e o autor github.com/isaac-const/botcraft (EXIF do WhatsApp), nas estáticas e nas animadas com áudio.
### Alterado
- O bloco de doação nos Ajustes ficou cerca de 25% menor e sem a frase sobre a conexão não oficial.

## [0.8.3] - 2026-12-10
### Corrigido
- A dobradura da marca sumia no canto de cima (mesma cor do corpo); agora aparece mais clara e um pouco maior, em todos os ícones.
- O nome do app na barra de cima fica alinhado com o corpo do bot.

## [0.8.2] - 2026-12-10
### Alterado
- A marca no canto de cima agora aparece sem o quadrado de fundo, só o bot, na cor de destaque do tema.

## [0.8.1] - 2026-12-10
### Adicionado
- A marca do app (o bot em forma de figurinha) no canto de cima, ao lado do nome, nas abas Início, Comandos e Menu. Ela usa a cor de destaque do tema.
### Corrigido
- O desenho do ícone ocupava demais o espaço que o lançador mostra; agora tem 44 dp de altura, com folga em volta (também no ícone temático).

## [0.8.0] - 2026-12-10
### Alterado
- Novo ícone: o bot em forma de figurinha, com antena, olhos e o canto dobrado, em cobalto, branco e azul-claro. Vale para o ícone do app (inclusive o temático do Android 13+) e para a notificação do bot.

## [0.7.0] - 2026-12-10
### Alterado
- Ajustes virou a quarta aba da barra de baixo (Início, Comandos, Menu, Ajustes). Saiu a engrenagem do topo. Nas subtelas dos Ajustes a barra continua visível, com a seta de voltar no topo.
### Adicionado
- `logo/`: 5 alternativas de logo em SVG (ícone claro, ícone escuro e só a marca) e a folha de comparação. Gerado por `logo/gerar.py`. Ainda não aplicado ao app.

## [0.6.0] - 2026-12-10
### Alterado
- O app é grátis e vive de doações: o bloco "O BotCraft é grátis", com a chave Pix e o botão de copiar, fica no topo dos Ajustes. Saiu a aba "Plano" (teste, Pro, preço), e a barra de baixo tem 3 abas.
### Removido
- O grupo "Conta" dos Ajustes (e-mail e plano), que não tinha função.

## [0.5.0] - 2026-12-10
### Adicionado
- Aba **QR** na tela Conectar, para quem tem a conta do WhatsApp em outro celular: o app mostra o QR do WhatsApp (muda sozinho) e o outro aparelho escaneia. No mesmo celular continua o código.
- Fonte Nunito (licença OFL, em `licencas/`) em todo o app, como no protótipo.
### Corrigido
- O campo do DDI mostrava `con.pais` em vez de "País".
- O filtro "Desligados" da aba Comandos ficava cortado com a fonte nova.
- A dica de "últimos usos" dizia só "em um grupo"; agora cita também a conversa privada.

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
