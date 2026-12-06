/* Textos (pt-BR) e catálogo. Todo texto da interface sai daqui por chave: t('chave').
   Dados de exemplo (grupos, usos recentes, número) estão marcados como exemplo na tela. */
const PT = {
  'app.nome': 'BotCraft Studio',
  'app.aviso': 'Não afiliado ao WhatsApp nem à Meta.',
  'nav.inicio': 'Início', 'nav.comandos': 'Comandos', 'nav.menu': 'Menu', 'nav.plano': 'Plano',
  'tema.claro': 'Usar tema claro', 'tema.escuro': 'Usar tema escuro', 'voltar': 'Voltar', 'fechar': 'Fechar', 'pronto': 'Pronto',

  'boas.titulo': 'O bot que faz o grupo funcionar',
  'boas.sub': 'Liga no seu celular, com o seu número. Você escolhe os comandos.',
  'boas.f1': 'Roda no seu aparelho. A sessão e as mensagens nunca vão para a nuvem.',
  'boas.f2': 'Na nuvem fica só a configuração: comandos, menu, idioma e plano.',
  'boas.f3': 'O celular precisa ficar ligado e com o app aberto em segundo plano.',
  'boas.riscoT': 'Antes de conectar: existe risco de banimento',
  'boas.riscoD': 'O bot usa uma biblioteca não oficial. O WhatsApp pode banir o número que você conectar. Se puder, use um número secundário.',
  'boas.ok': 'Entendi que meu número pode ser banido',
  'boas.seguir': 'Continuar',

  'con.titulo': 'Conectar o número',
  'con.codigo': 'Código', 'con.qr': 'QR',
  'con.p1': 'Digite o número que vai usar o bot',
  'con.numero': 'Número com DDD', 'con.gerar': 'Gerar código',
  'con.p2': 'Digite este código no WhatsApp',
  'con.exemplo': 'Código de exemplo, não funciona',
  'con.s1': 'Abra o WhatsApp neste celular.',
  'con.s2': 'Toque em Aparelhos conectados.',
  'con.s3': 'Toque em Conectar com número de telefone.',
  'con.s4': 'Digite o código de 8 caracteres e volte aqui.',
  'con.digitei': 'Já digitei o código', 'con.novo': 'Gerar outro código', 'con.copiar': 'Copiar código', 'con.copiado': 'Código copiado',
  'con.qrT': 'Tem um segundo aparelho?',
  'con.qrD': 'Abra este app nele, vá em Aparelhos conectados e escaneie o QR. No mesmo celular, use o código.',
  'con.qrEx': 'QR de exemplo, não funciona',
  'con.dica': 'Sem sinal? O código vale por poucos minutos. Gere outro se passar do tempo.',

  'est.conectado': 'Bot ligado', 'est.conectadoD': 'Respondendo em {n} grupos.', 'est.conectadoA': 'Pausar bot',
  'est.conectando': 'Conectando', 'est.conectandoD': 'Pode levar alguns segundos.', 'est.conectandoA': 'Cancelar',
  'est.reconectando': 'Reconectando', 'est.reconectandoD': 'A conexão caiu. O bot tenta de novo sozinho.', 'est.reconectandoA': 'Parar de tentar',
  'est.desconectado': 'Bot desligado', 'est.desconectadoD': 'Ligue para ele voltar a responder.', 'est.desconectadoA': 'Ligar bot',
  'est.expirada': 'Sessão expirada', 'est.expiradaD': 'O WhatsApp pediu para conectar de novo. Seus ajustes continuam salvos.', 'est.expiradaA': 'Conectar de novo',
  'est.recusada': 'Versão recusada', 'est.recusadaD': 'O WhatsApp não aceitou a versão do bot. Atualize o BotCraft Studio.', 'est.recusadaA': 'Atualizar app',
  'est.pausado': 'Bot pausado', 'est.pausadoD': 'O Android fechou o app para poupar bateria. Abra para ele voltar.', 'est.pausadoA': 'Reabrir bot',
  'est.simular': 'Simular estado (só no protótipo)',

  'ini.titulo': 'Início',
  'ini.numero': 'Número conectado', 'ini.exemplo': 'dados de exemplo',
  'ini.grupos': 'Grupos ativos', 'ini.comandos': 'Comandos ligados', 'ini.de': 'de',
  'ini.recentes': 'Últimos usos',
  'ini.bateriaT': 'O Android pode fechar o bot',
  'ini.bateriaD': 'A otimização de bateria derruba apps em segundo plano. Libere o BotCraft para ele não pausar.',
  'ini.bateriaA': 'Resolver em 3 passos',
  'ini.bateriaS1': 'Abra os ajustes do app BotCraft Studio.',
  'ini.bateriaS2': 'Toque em Bateria.',
  'ini.bateriaS3': 'Escolha Sem restrições.',
  'ini.bateriaOk': 'Já fiz isso',
  'ini.notif': 'Notificação fixa', 'ini.notifT': 'BotCraft ligado', 'ini.notifD': '{n} grupos ativos',
  'ini.teste': 'Teste grátis: restam {dias} dias',
  'ini.pro': 'Ver plano',

  'cmd.titulo': 'Comandos', 'cmd.busca': 'Buscar comando', 'cmd.vazio': 'Nenhum comando com esse nome.',
  'cmd.futuro': 'Em breve', 'cmd.admins': 'Só admins', 'cmd.todos': 'Todos',
  'cmd.quem': 'Quem pode usar', 'cmd.ligado': 'Ligado', 'cmd.apelidos': 'Apelidos', 'cmd.novoApelido': 'Novo apelido', 'cmd.add': 'Adicionar',
  'cmd.grupos': 'Nos grupos', 'cmd.remover': 'Remover apelido',
  'cmd.ligadosN': '{n} de {m} ligados',

  'pk.fig': 'Figurinhas', 'pk.midia': 'Mídia', 'pk.grupo': 'Grupo', 'pk.diver': 'Diversão', 'pk.jogos': 'Jogos e economia', 'pk.alertas': 'Alertas',

  'c.s': 'Cria figurinha mantendo a proporção.', 'c.fs': 'Cria figurinha amassando até 1:1.', 'c.cs': 'Cria figurinha cortando até 1:1.',
  'c.sa': 'Figurinha com áudio, até 30 s.', 'c.fsa': 'Amassada até 1:1, com áudio.', 'c.csa': 'Cortada até 1:1, com áudio.',
  'c.midia': 'Extrai a foto ou o vídeo de uma figurinha.',
  'c.dl': 'Baixa o vídeo de um link.', 'c.t': 'Transcreve um áudio em texto.', 'c.traduzir': 'Traduz a mensagem marcada.',
  'c.menu': 'Mostra o menu de comandos.', 'c.antilink': 'Apaga links de quem não é admin.', 'c.aniversarios': 'Avisa os aniversários do grupo.',
  'c.lembretes': 'Cria lembretes para o grupo.', 'c.todos': 'Marca todo mundo do grupo.', 'c.boasvindas': 'Recebe quem entra no grupo.',
  'c.sorteio': 'Sorteia alguém ou uma opção.', 'c.ship': 'Mede a química entre duas pessoas.', 'c.roleta': 'Gira a roleta do grupo.',
  'c.adedanha': 'Jogo de palavras por letra.', 'c.medidores': 'Mede o quanto alguém é isso ou aquilo.', 'c.rei': 'Coroa o rei do grupo.',
  'c.saldo': 'Mostra suas moedas.', 'c.diaria': 'Pega as moedas do dia.', 'c.ranking': 'Quem tem mais moedas.',
  'c.apostas': 'Apostas com a moeda do grupo. Sem dinheiro real.', 'c.duelo': 'Duelo de moedas entre duas pessoas.',
  'c.ofertas': 'Avisa quando uma oferta com sua palavra aparece.',

  'menu.titulo': 'Menu do bot', 'menu.previa': 'O grupo vai ver',
  'menu.prefixo': 'Prefixo', 'menu.abertura': 'Mensagem de abertura', 'menu.secoes': 'Seções',
  'menu.secaoNome': 'Nome da seção', 'menu.mostrar': 'Mostrar seção', 'menu.subir': 'Subir seção', 'menu.descer': 'Descer seção',
  'menu.padrao': 'Oi! Eu sou o bot do grupo. Veja o que sei fazer:',
  'menu.chamar': 'Aperte em um comando para ver os detalhes.',

  'pl.titulo': 'Plano', 'pl.teste': 'Teste grátis', 'pl.restam': 'Restam {dias} dias',
  'pl.pro': 'Pro', 'pl.preco': '{preço} por mês', 'pl.r1': '{recurso}', 'pl.r2': '{recurso}', 'pl.r3': '{recurso}',
  'pl.pagar': 'Como pagar', 'pl.pagarD': '{forma de pagamento}', 'pl.assinar': 'Assinar o Pro', 'pl.breve': 'Pagamento ainda não definido',
  'pl.nota': 'Os valores e recursos entre chaves ainda não foram decididos.',

  'g.s1': 'Família Silva', 'g.s2': 'Turma do futsal', 'g.s3': 'Trabalho: equipe',
  'u.1': 'Figurinha em Turma do futsal', 'u.2': 'Menu em Família Silva', 'u.3': 'Sorteio em Trabalho: equipe', 'u.4': 'Baixar vídeo em Turma do futsal',
  'tempo.min': 'há {n} min',
  'toast.salvo': 'Salvo',
};

const t = (k, v) => {
  let s = PT[k] ?? k;
  if (v) for (const x in v) s = s.replaceAll('{' + x + '}', v[x]);
  return s;
};

/* Catálogo: pacotes e comandos. `on` = ligado, `admin` = só admins. */
const GRUPOS = ['s1', 's2', 's3'];
const mk = (k, aliases, on = true, admin = false) => ({ k, aliases, on, admin, grupos: { s1: true, s2: true, s3: true } });
const PACOTES = [
  { id: 'fig', cmds: [mk('s', ['s', 'fig']), mk('fs', ['fs']), mk('cs', ['cs']), mk('sa', ['sa']), mk('fsa', ['fsa']), mk('csa', ['csa']), mk('midia', ['midia'])] },
  { id: 'midia', cmds: [mk('dl', ['dl', 'baixar']), mk('t', ['t', 'transcrever']), mk('traduzir', ['traduzir', 'tr'], false)] },
  { id: 'grupo', cmds: [mk('menu', ['menu', 'ajuda']), mk('antilink', ['antilink'], true, true), mk('aniversarios', ['niver'], true, true), mk('lembretes', ['lembrar']), mk('todos', ['todos'], true, true), mk('boasvindas', ['boasvindas'], false, true)] },
  { id: 'diver', cmds: [mk('sorteio', ['sorteio']), mk('ship', ['ship']), mk('roleta', ['roleta'], false), mk('adedanha', ['adedanha'], false), mk('medidores', ['medidor'], false), mk('rei', ['rei'])] },
  { id: 'jogos', cmds: [mk('saldo', ['saldo']), mk('diaria', ['diaria']), mk('ranking', ['ranking']), mk('apostas', ['apostar'], false), mk('duelo', ['duelo'], false)] },
  { id: 'alertas', futuro: true, cmds: [mk('ofertas', ['ofertas'], false)] },
];
