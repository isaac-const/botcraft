# BotCraft Studio: 3 direções de interface

Protótipo clicável, estático (HTML, CSS e JS sem biblioteca). Abra `index.html` por um servidor local (`python3 -m http.server`) e acesse pelo celular. Nada aqui fala com o WhatsApp.

**Construído (nas 3 direções, mesmo comportamento):** 1 boas-vindas e aviso de risco, 3 conectar (código e QR), 4 início (7 estados de conexão, alerta de bateria, notificação fixa), 5 comandos (pacotes, busca, liga e desliga, folha com apelidos, permissão e grupos), 7 menu com prévia ao vivo como conversa, 9 plano (só marcadores `{preço}`, `{recurso}`, `{dias}`, `{forma de pagamento}`).
**Não construído:** 2 conta e teste, 6 grupos, 8 idioma, 10 ajuda e privacidade, 11 configurações. Estados vazio e sem permissão só existem na busca vazia; offline e plano vencido não foram desenhados.
**Dados de exemplo:** número, grupos e últimos usos estão marcados "dados de exemplo". O código de pareamento e o QR são falsos e dizem isso na tela.
**Textos:** todos saem de chaves em `shared/dados.js` (pt-BR). en e es entram como outros dicionários.

## Gesto central (as 3 direções)
A prévia do menu é uma conversa: o usuário vê o balão `!menu` e a resposta do bot mudando enquanto digita a abertura, troca o prefixo, renomeia, esconde ou reordena seções, e liga ou desliga comandos. A posição da prévia muda por direção.

## A · Balcão
**Ideia:** loja de bairro bem cuidada. Terracota e areia, títulos serifados, formas macias de 9 pontas. Para quem quer o app acolhedor e calmo, pessoa comum que administra o grupo da família ou da turma.
- Cor: primária `#9A3F1F` (escuro `#FFB598`), apoio verde-azulado `#1B6B62`, fundo `#FFF8F2` (escuro `#1B120D`). Cor dinâmica: semente terracota.
- Tipo: títulos "Iowan Old Style/Palatino/Georgia" 700 a 34 px; corpo sistema 16 px; comandos em mono.
- Forma: cartões 28, botões pílula, hero 40, folha 36; selo cookie de 9 pontas suave.
- Espaço: 18 px de margem, 14 de intervalo. Alvos 48 a 56 px.
- Movimento: mola no interruptor, selo gira ao passar, folha sobe 350 ms. Reduzir movimento desliga tudo.
- Prévia do menu: fixa no topo, editor rola embaixo.
- **Sacrifica:** densidade (uma tela mostra menos comandos) e cara de "ferramenta". Ganha: confiança e leveza.

## B · Oficina
**Ideia:** console de quem monta coisas. Escuro primeiro, mono, amarelo ácido, cantos cortados, barra flutuante. Para quem gosta de controle e administra vários grupos.
- Cor: primária `#E6F04A` no escuro e `#565D00` no claro; apoio ciano `#7FD1E8`; fundo `#0D0E0B` (claro `#F5F6EC`).
- Tipo: títulos mono minúsculos com prefixo `>`, seções em caixa alta com `//`, corpo 15 px.
- Forma: cartões 14, botões 12, hexágono no selo, hero com canto cortado.
- Espaço: 14 px de margem, 4 a 10 de intervalo (denso).
- Movimento: mola curta; barra flutuante expande só o item atual.
- Prévia do menu: fixa embaixo (o editor fica no alto, mais perto do teclado).
- **Sacrifica:** acolhimento e apelo para quem não é técnico; mono cansa em texto longo. Ganha: velocidade e muita informação por tela.

## C · Roda
**Ideia:** festa do grupo. Cobalto e coral sobre creme, tipografia enorme, comandos em cartões quadrados, status que ocupa a tela. Para público jovem, grupos de diversão e jogos.
- Cor: primária `#2745C9` (escuro `#B7C4FF`), sol `#FFD24D`, coral `#C23A24`, fundo `#FBF8F1` (escuro `#101223`).
- Tipo: títulos 900 a 42 px, corpo 16 px; números 40 px.
- Forma: cartões 32, botões 28, hero 48, folha 40; selo cookie de 12 pontas (sol).
- Espaço: 18 px de margem, 12 a 16 de intervalo.
- Movimento: igual ao A, indicador de navegação grande.
- Prévia do menu: fixa no topo e maior (320 px).
- **Sacrifica:** densidade (comandos em 2 colunas mostram menos texto) e sobriedade. Ganha: personalidade e leitura rápida do status.


## D · Roda 2 (evolução da C, pedido do Isaac)
Pasta `d/`. Mesmas telas da C, com estes ganhos:
- **Localizar-se:** o botão da barra de baixo mostra um selo vermelho com o número de coisas que precisam de atenção; o conectar tem passos 1, 2, 3; o início tem "Deixe o bot pronto" (4 passos com anel de progresso, cada um leva ao lugar certo); cada pacote tem cor e ícone próprios e a contagem de ligados (ex.: 6/7), repetidos na lista, no cabeçalho do pacote e nas seções do menu.
- **Dinâmico:** cada estado do bot tem a sua forma (cookie respirando = ligado, gira = conectando, pentágono que treme = erro, círculo parado = desligado); números contam ao abrir o início; tela entra com deslize; interruptores com mola.
- **Fácil de ler:** tamanho do texto (pequeno, médio, grande), densidade compacta, filtro Todos, Ligados, Desligados, e grade ou lista nos comandos.
- **Intuitivo:** ligar ou desligar mostra aviso com "Desfazer"; interruptor do pacote inteiro; na prévia do menu, tocar num comando abre a edição dele; prévia pode ser ampliada; "Restaurar menu padrão".
- **Personalizável (botão no topo, escolhas ficam salvas):** tema (sistema, claro, escuro), cor de destaque (cobalto, coral, menta, sol, rosa), tamanho do texto, densidade, lista ou grade, movimento reduzido, e quais blocos aparecem no início.
- Contraste: todas as combinações de cor de destaque, claro e escuro, passam de 5:1 (conferido por script).
- **Sacrifica:** simplicidade de código (mais estado para manter) e um pouco de calma visual: mais coisas na tela que a C. Mitigação: o checklist some quando tudo está pronto e cada bloco do início pode ser desligado.
- Limites: o tamanho do texto usa a propriedade `zoom` do CSS (Chrome, Safari e Firefox 126 ou mais); no app nativo vira a escala de fonte do sistema. Arrastar para reordenar seções não foi feito (usa setas).

## Comparação

| | A · Balcão | B · Oficina | C · Roda |
|---|---|---|---|
| Tom | acolhedor | técnico | divertido |
| Densidade | média | alta | baixa |
| Status lido em 1 segundo | bom | médio | ótimo |
| Menu com prévia perto do polegar | topo | embaixo | topo grande |
| Comandos por tela (celular) | 6 | 7 | 4 a 6 |
| Cai bem no escuro | bom | ótimo | bom |
| Parece "ferramenta de bot" | pouco | muito | pouco |
| Risco de cansar | baixo | texto mono longo | tipografia pesada |

Contraste: todos os pares de texto e fundo dos tokens passam de 4,5:1 (claro e escuro, conferido por script). Contornos de interruptor e campo ficam entre 3,2 e 4,3:1.

## Recomendação
**A, com a cor de status da C.** O produto vende "interface fácil", e quem paga é gente que administra grupo, não programadora. O A é o mais calmo para quem conecta o número pela primeira vez (momento de maior medo, por causa do aviso de banimento) e deixa a prévia do menu no topo, onde ela é o centro. Pegar da C o selo grande de status e os números grandes no início, e da B o modo escuro como padrão opcional. A B só vale se o público for de administradores avançados; a C se o foco for grupos de jogos.

## Não verificado
- Se o app real usa Compose (nativo) e quais componentes do Material 3 Expressive existem nele. Aqui a forma, o interruptor, a folha e a barra foram aproximados em CSS.
- Se a biblioteca oferece código de pareamento e roda estável em segundo plano (teste de um dia planejado no briefing).
- Fontes: só pilhas do sistema, sem arquivos de fonte. O visual muda um pouco entre aparelhos.
- Testado só no Chromium com tela de 360 e 412 px. Não testei leitor de tela real, tablet nem dobrável.
