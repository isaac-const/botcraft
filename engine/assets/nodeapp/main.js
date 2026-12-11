// Motor do BotCraft: Baileys dentro do app. Conversa com o Kotlin só por arquivos em work/:
//   cfg.json (Kotlin -> Node): prefixo, ligado, silêncio, comandos
//   pair.txt / qr.txt / sair.txt (Kotlin -> Node): pedidos do usuário (qr.txt = conectar por QR)
//   set-*.txt (Kotlin -> Node): linhas "jid<TAB>1|0" para ligar/desligar o bot num grupo ("*<TAB>0" desliga todos); grupos-atualizar.txt pede nova leitura
//   grupos.json (Node -> Kotlin): lista de grupos com o campo ativo
//   prank-grupo.txt (id do grupo) -> prank-participantes.json; prank-enviar.json (citação falsa) -> prank-resultado.json
//   estado.json (Node -> Kotlin): estado, código de pareamento, texto do QR, número, uso recente
//   in/ e out/: imagens para o Kotlin virar WebP 512x512
const fs = require('fs'), path = require('path'), os = require('os');
const I = require('./i18n.js');
const base = process.argv[2];
const authDir = path.join(base, 'auth'), work = path.join(base, 'work'), tmp = path.join(work, 'tmp');
for (const d of ['in', 'out', 'tmp']) fs.mkdirSync(path.join(work, d), { recursive: true });
os.tmpdir = () => tmp; require('module').syncBuiltinESMExports(); // Android não tem /tmp
const f = (n) => path.join(work, n);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
// Registro também em arquivo (pasta externa do app, que o adb lê), para achar o motivo quando algo falha no celular.
const log = (m) => {
  const l = `${new Date().toISOString().slice(0, 19).replace('T', ' ')} ${m}`; console.log(l);
  try {
    const d = cfg.logDir; if (!d) return; const a = path.join(d, 'botcraft-log.txt');
    try { if (fs.statSync(a).size > 300000) fs.renameSync(a, a + '.antigo'); } catch {}
    fs.appendFileSync(a, l + '\n');
  } catch {}
};
process.on('uncaughtException', (e) => log('ERRO ' + e.stack.split('\n').slice(0, 3).join(' | ')));
process.on('unhandledRejection', (e) => log('REJEIÇÃO ' + (e && e.message)));

let cfg = { prefixo: '!', ligado: false, silencio: false, de: '22:00', ate: '07:00', comandos: [] }, cfgM = 0;
const est = { estado: 'desconectado', registrado: false, codigo: null, qr: null, numero: null, erro: null, usos: [] };
const salvar = () => { try { fs.writeFileSync(f('estado.tmp'), JSON.stringify(est)); fs.renameSync(f('estado.tmp'), f('estado.json')); } catch {} };
const poe = (p) => { Object.assign(est, p); salvar(); };
const lerCfg = () => { try { const m = fs.statSync(f('cfg.json')).mtimeMs; if (m !== cfgM) { cfgM = m; cfg = { ...cfg, ...JSON.parse(fs.readFileSync(f('cfg.json'), 'utf8')) }; } } catch {} };

(async () => {
  const B = await import('@whiskeysockets/baileys');
  const pino = require('pino');
  let auth, sock = null, tentativas = 0, abrindo = false, pedidoCodigo = null, abertoEm = 0, pedindo = false, prontoParaCodigo = false, reabrir = false, pedidoQr = false;
  const carregarAuth = async () => { auth = await B.useMultiFileAuthState(authDir); est.registrado = !!auth.state.creds.registered; };
  await carregarAuth(); salvar();
  const contagem = new Map(), enviados = new Set();
  const enviado = (id) => { enviados.add(id); if (enviados.size > 500) enviados.delete(enviados.values().next().value); };
  const db = require('./db.js')(f('dados.json'));
  // Lista de grupos para a tela Grupos do app. O bot só responde em grupo onde o dono ligou (db.d.ativos).
  let grupos = []; try { grupos = JSON.parse(fs.readFileSync(f('grupos.json'), 'utf8')).grupos.map(({ id, nome, membros }) => ({ id, nome, membros })); } catch {}
  let gruposEm = 0, buscandoGrupos = false;
  const salvarGrupos = (erro = null) => { try { fs.writeFileSync(f('grupos.tmp'), JSON.stringify({ t: Date.now(), erro, grupos: grupos.map((g) => ({ ...g, ativo: !!db.d.ativos?.[g.id] })) })); fs.renameSync(f('grupos.tmp'), f('grupos.json')); } catch {} };
  const ligarGrupo = (jid, on) => { db.d.ativos ??= {}; if (on) db.d.ativos[jid] = true; else delete db.d.ativos[jid]; db.agora(); salvarGrupos(); };
  // Prank: lista as pessoas de um grupo e manda uma resposta citando uma mensagem que a pessoa nunca escreveu.
  const gravar = (nome, obj) => { try { fs.writeFileSync(f(nome + '.tmp'), JSON.stringify(obj)); fs.renameSync(f(nome + '.tmp'), f(nome + '.json')); } catch {} };
  // Contatos para a tela Prank: guardados dos eventos do WhatsApp (agenda, conversas, histórico) e de quem já falou com o bot.
  // db.d.contatos: jid -> { n: nome, a: 1 se o nome vem da agenda do celular }
  const ehPrivado = (jid) => /^\d{5,20}(:\d+)?@(s\.whatsapp\.net|lid)$/.test(jid || '');
  const guardarContato = (jid, nome, agenda) => {
    if (!ehPrivado(jid)) return;
    jid = jid.replace(/:\d+@/, '@');
    const c = (db.d.contatos ??= {});
    const at = c[jid];
    if (!at) { if (Object.keys(c).length > 5000) return; c[jid] = { n: nome || '', a: agenda && nome ? 1 : 0 }; db.salvar(); return; }
    if (!nome || (at.a && !agenda) || at.n === nome) return;
    at.n = nome; at.a = agenda ? 1 : 0; db.salvar();
  };
  const contatosDe = (lista) => { for (const c of lista || []) try {
    const nome = c.name || c.verifiedName || c.notify || c.pushName || '';
    guardarContato(c.id, nome, !!c.name);
    if (c.lid) guardarContato(c.lid, nome, !!c.name);
    if (c.phoneNumber) guardarContato(c.phoneNumber, nome, !!c.name);
  } catch {} };
  const chatsDe = (lista) => { for (const c of lista || []) try { guardarContato(c.id, c.name || c.displayName || '', false); } catch {} };
  async function listaPrivados() {
    const meu = ((sock?.user?.id || '').split(':')[0].split('@')[0]), meuLid = ((sock?.user?.lid || '').split(':')[0].split('@')[0]);
    const mapa = new Map(); // chave = número (ou jid de @lid sem número) para juntar duplicados
    for (const [jid, c] of Object.entries(db.d.contatos || {})) {
      const id = jid.split('@')[0]; if (id === meu || id === meuLid || id === '0') continue;
      let pn = jid;
      if (jid.endsWith('@lid')) { try { pn = (await sock.signalRepository.lidMapping.getPNForLID(jid)) || jid; } catch {} }
      pn = String(pn).replace(/:\d+@/, '@');
      const num = pn.endsWith('@s.whatsapp.net') ? pn.split('@')[0] : '';
      const nome = c.n || (db.d.nomes || {})[jid] || (db.d.privados || {})[jid] || '';
      const ant = mapa.get(pn);
      if (!ant || (!ant.nome && nome) || (nome && c.a && !ant.agenda)) mapa.set(pn, { jid: pn, nome: nome || (num ? '+' + num : 'Sem nome'), numero: num ? '+' + num : '', agenda: !!c.a, admin: false, tem: !!nome });
    }
    for (const [jid, nome] of Object.entries(db.d.privados || {})) { // quem falou com o bot antes de existir a lista de contatos
      const pn = jid.replace(/:\d+@/, '@'); if (!mapa.has(pn) && ![...mapa.values()].some((x) => x.jid === pn)) mapa.set(pn, { jid: pn, nome, numero: pn.endsWith('@s.whatsapp.net') ? '+' + pn.split('@')[0] : '', agenda: false, admin: false, tem: true });
    }
    return [...mapa.values()].sort((a, b) => (b.tem - a.tem) || a.nome.localeCompare(b.nome, 'pt')).map(({ jid, nome, numero, agenda, admin }) => ({ jid, nome, numero, agenda, admin }));
  }
  async function prankParticipantes(grupo) {
    try {
      if (!sock || est.estado !== 'conectado') throw new Error('desconectado');
      if (grupo === 'privado') return gravar('prank-participantes', { grupo, t: Date.now(), participantes: await listaPrivados() });
      const meta = await sock.groupMetadata(grupo), nomes = db.d.nomes || {};
      const lista = (meta.participants || []).map((p) => {
        const numero = (p.phoneNumber || (p.id.endsWith('@s.whatsapp.net') ? p.id : '')).split('@')[0].split(':')[0];
        return { jid: p.id, nome: nomes[p.id] || nomes[p.phoneNumber] || nomes[p.lid] || (numero ? '+' + numero : 'Sem nome'), admin: p.admin === 'admin' || p.admin === 'superadmin' };
      }).sort((a, b) => a.nome.localeCompare(b.nome, 'pt'));
      gravar('prank-participantes', { grupo, t: Date.now(), participantes: lista });
    } catch (e) { log('prank participantes falhou: ' + e.message); gravar('prank-participantes', { grupo, t: Date.now(), participantes: [], erro: e.message }); }
  }
  // Pede ao WhatsApp a agenda de contatos (uma vez por dia): é de onde vêm os nomes e as conversas antigas.
  async function sincronizarContatos(s) {
    try {
      if (s !== sock || Date.now() - (db.d.contatosEm || 0) < 24 * 3600e3) return;
      db.d.contatosEm = Date.now(); db.agora();
      await s.resyncAppState(B.ALL_WA_PATCH_NAMES || ['critical_block', 'critical_unblock_low', 'regular_high', 'regular_low', 'regular'], true);
      log('contatos sincronizados: ' + Object.keys(db.d.contatos || {}).length);
    } catch (e) { log('sincronizar contatos falhou: ' + e.message); db.d.contatosEm = 0; }
  }
  async function prankEnviar(p) {
    try {
      if (!sock || est.estado !== 'conectado') throw new Error('O bot não está conectado.');
      const grupo = /@g\.us$/.test(p.chatId || ''), privado = /^\d{10,15}@s\.whatsapp\.net$|@lid$/.test(p.chatId || '');
      if (!(grupo && p.victimJid) && !privado) throw new Error('Faltou o grupo ou a pessoa.');
      if (!p.fakeText || !p.replyText) throw new Error('Faltou algum dos textos.');
      const citada = { key: { remoteJid: p.chatId, fromMe: false, id: 'FAKE_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8), ...(grupo ? { participant: p.victimJid } : {}) }, message: { conversation: String(p.fakeText).slice(0, 500) } };
      const r = await sock.sendMessage(p.chatId, { text: String(p.replyText).slice(0, 500) }, { quoted: citada }); if (r?.key?.id) enviado(r.key.id);
      log('prank enviado em ' + p.chatId); gravar('prank-resultado', { id: p.id, ok: true });
    } catch (e) { log('prank falhou: ' + e.message); gravar('prank-resultado', { id: p.id, ok: false, erro: e.message }); }
  }
  async function buscarGrupos(forcar) {
    if (buscandoGrupos || !sock || est.estado !== 'conectado' || (!forcar && Date.now() - gruposEm < 60000)) return;
    buscandoGrupos = true;
    try {
      const todos = await sock.groupFetchAllParticipating();
      grupos = Object.values(todos).map((g) => ({ id: g.id, nome: g.subject || '', membros: (g.participants || []).length })).sort((a, b) => a.nome.localeCompare(b.nome, 'pt'));
      gruposEm = Date.now(); salvarGrupos(); log('grupos: ' + grupos.length);
    } catch (e) { log('grupos falhou: ' + e.message); salvarGrupos('falha'); } finally { buscandoGrupos = false; }
  }
  const C = require('./comandos.js')({ B, pino, db, cfg: () => cfg, sock: () => sock, work, sleep, log, enviado });

  const silencioAgora = () => {
    if (!cfg.silencio) return false;
    const n = new Date(), a = n.getHours() * 60 + n.getMinutes(), h = (s) => { const [x, y] = s.split(':').map(Number); return x * 60 + y; };
    const d = h(cfg.de), t = h(cfg.ate);
    return d <= t ? a >= d && a < t : a >= d || a < t;
  };
  const achar = (nome) => cfg.comandos.find((c) => c.aliases.includes(nome)) || cfg.comandos.find((c) => I.apelidos(c.k).includes(nome)); // apelidos de todos os idiomas também valem

  const ligado = (k) => !!cfg.comandos.find((c) => c.k === k)?.on;

  // Nomes (pushName) de quem escreve nos grupos, para a tela Prank mostrar nomes em vez de números.
  const guardarNome = (msg) => {
    if (!msg.key.participant && ehPrivado(msg.key.remoteJid)) guardarContato(msg.key.remoteJid, msg.key.fromMe ? '' : msg.pushName, false);
    const jid = msg.key.participant || (msg.key.remoteJid?.endsWith('@s.whatsapp.net') ? msg.key.remoteJid : null), nome = msg.pushName;
    if (!jid || !nome || msg.key.fromMe) return;
    if (!msg.key.participant && /@(s\.whatsapp\.net|lid)$/.test(msg.key.remoteJid || '')) { db.d.privados ??= {}; if (db.d.privados[jid] !== nome) { if (Object.keys(db.d.privados).length > 500) db.d.privados = {}; db.d.privados[jid] = nome; db.salvar(); } }
    db.d.nomes ??= {}; if (db.d.nomes[jid] === nome) return;
    if (Object.keys(db.d.nomes).length > 3000) db.d.nomes = {};
    db.d.nomes[jid] = nome; db.salvar();
  };
  async function aoReceber({ messages, type }) {
    for (const msg of messages || []) try { guardarNome(msg); } catch {}
    if (type !== 'notify' || !cfg.ligado) return;
    for (const msg of messages) {
      try {
        const m = msg.message; if (!m || enviados.has(msg.key.id)) continue;
        const jid = msg.key.remoteJid; if (!jid || jid === 'status@broadcast' || jid.endsWith('@newsletter')) continue;
        const grupo = B.isJidGroup(jid), eu = msg.key.fromMe;
        const bruto = (m.conversation || m.extendedTextMessage?.text || m.imageMessage?.caption || m.videoMessage?.caption || '').trim();
        if (grupo && db.d.ativos?.[jid]) C.contar(jid, eu ? sock.user?.id : msg.key.participant, eu ? '' : msg.pushName, m); // atividade do grupo
        if (grupo && !eu && db.d.ativos?.[jid] && msg.key.participant && await C.moderar(msg, jid, bruto, bruto.startsWith(cfg.prefixo))) continue; // anti-link e palavras bloqueadas
        if (!bruto.startsWith(cfg.prefixo)) continue;
        // Em grupo o bot só responde onde o dono ligou com !ativar (só o dono liga e desliga).
        if (grupo && eu) {
          const w = bruto.slice(cfg.prefixo.length).trim().toLowerCase();
          const liga = I.apelidos('ativar').includes(w), desliga = I.apelidos('desativar').includes(w);
          if (liga || desliga) {
            ligarGrupo(jid, liga); if (!grupos.some((g) => g.id === jid)) buscarGrupos(true);
            await C.enviar(jid, { text: I.T(cfg.idioma || 'pt', liga ? 'ativado' : 'desativado') }); continue;
          }
        }
        if (grupo && !db.d.ativos?.[jid]) continue;
        const quem = eu ? (sock.user?.id || '').replace(/:\d+@/, '@') : (msg.key.participant || jid), quemId = C.idDe(quem);
        const meta = grupo ? await C.meta(jid) : null;
        const admin = !grupo || eu || C.ehAdmin(meta, quem);
        const nomeUsuario = eu ? '' : msg.pushName || '';
        const corpo = bruto.slice(cfg.prefixo.length), nome = corpo.split(/\s+/)[0].toLowerCase(), args = corpo.replace(/^\S+\s*/, '');
        const cmd = achar(nome);
        if (!cmd || !cmd.on || !C.H[cmd.k]) continue;
        if (silencioAgora()) continue;
        if (cmd.admin && !admin) continue;
        const jid2 = jid;
        const ctx = m.extendedTextMessage?.contextInfo || m.imageMessage?.contextInfo;
        const c = { msg, jid: jid2, grupo, quem, quemId, escopo: jid2, nomeUsuario, cmd, nome, pre: cfg.prefixo, args, mencionados: ctx?.mentionedJid || [], admin };
        const ok = await C.H[cmd.k](c);
        if (ok) { est.usos = [{ t: Date.now(), k: cmd.k, onde: meta?.subject || '' }, ...est.usos].slice(0, 10); salvar(); log('comando ' + cmd.k); }
      } catch (e) { log('falha no comando: ' + e.message); }
    }
  }

  function abrir() {
    if (sock || abrindo) return; abrindo = true; abertoEm = Date.now();
    const s = B.makeWASocket({ auth: auth.state, logger: pino({ level: 'silent' }), printQRInTerminal: false, browser: B.Browsers.ubuntu('Chrome') });
    sock = s; abrindo = false; prontoParaCodigo = false; reabrir = false;
    s.ev.on('creds.update', async () => { await auth.saveCreds(); est.registrado = !!auth.state.creds.registered; salvar(); });
    s.ev.on('messages.upsert', aoReceber);
    s.ev.on('contacts.upsert', (l) => contatosDe(l));
    s.ev.on('contacts.update', (l) => contatosDe(l));
    s.ev.on('chats.upsert', chatsDe);
    s.ev.on('chats.update', chatsDe);
    s.ev.on('messaging-history.set', (h) => { contatosDe(h.contacts); chatsDe(h.chats); });
    s.ev.on('group-participants.update', (u) => C.aoMudarParticipantes(u));
    s.ev.on('groups.upsert', () => setTimeout(() => buscarGrupos(false), 5000));
    s.ev.on('connection.update', async (u) => {
      if (s !== sock) return;
      if (u.qr) { prontoParaCodigo = true; if (pedidoQr) poe({ qr: u.qr, estado: 'conectando', erro: null }); }
      if (u.connection === 'connecting') poe({ estado: tentativas > 0 ? 'reconectando' : 'conectando' });
      if (u.connection === 'open') { tentativas = 0; pedidoCodigo = null; pedidoQr = false; poe({ estado: 'conectado', codigo: null, qr: null, erro: null, registrado: true, numero: '+' + (s.user?.id || '').split(':')[0].split('@')[0].replace(/\d(?=\d{4})/g, '•') }); log('conectado'); setTimeout(() => buscarGrupos(true), 4000); setTimeout(() => sincronizarContatos(s), 9000); }
      if (u.connection === 'close') {
        sock = null; const c = u.lastDisconnect?.error?.output?.statusCode; log('fechou ' + c);
        if (c === B.DisconnectReason.loggedOut) { const estava = est.registrado; await limparSessao(); pedidoCodigo = null; poe(estava ? { estado: 'expirada', codigo: null, numero: null } : { estado: 'desconectado', codigo: null, erro: 'codigo' }); return; }
        if (pedidoQr && c === B.DisconnectReason.timedOut) { pedidoQr = false; poe({ estado: 'desconectado', qr: null, erro: 'qr' }); return; }
        if (c === 405 || c === B.DisconnectReason.forbidden) { poe({ estado: 'recusada' }); return; }
        if (c !== B.DisconnectReason.restartRequired && !cfg.ligado && !pedidoCodigo && !pedidoQr) { poe({ estado: 'desconectado' }); return; }
        reabrir = true; poe({ estado: 'reconectando' });
        await sleep(c === B.DisconnectReason.restartRequired ? 500 : 3000 + 3000 * Math.min(tentativas++, 6)); abrirSeDeve();
      }
    });
  }
  const fechar = () => { const s = sock; sock = null; try { s?.end(undefined); } catch {} };
  const abrirSeDeve = () => { if (!sock && (cfg.ligado || pedidoCodigo || reabrir) && est.estado !== 'expirada' && est.estado !== 'recusada') abrir(); };
  async function limparSessao() { try { fs.rmSync(authDir, { recursive: true, force: true }); } catch {} await carregarAuth(); poe({ registrado: false }); }

  // Laço de 1 segundo: lê pedidos do Kotlin.
  setInterval(async () => {
    lerCfg();
    if (!fs.existsSync(f('estado.json'))) salvar(); // o app apaga o arquivo ao abrir; o estado real do Node é reescrito na hora
    if (fs.existsSync(f('sair.txt'))) {
      fs.unlinkSync(f('sair.txt'));
      try { await sock?.logout(); } catch {} fechar(); await limparSessao(); db.d.ativos = {}; db.agora(); grupos = []; salvarGrupos(); pedidoCodigo = null; pedidoQr = false; poe({ estado: 'desconectado', codigo: null, qr: null, numero: null, erro: null });
    }
    if (fs.existsSync(f('prank-grupo.txt'))) { const g = fs.readFileSync(f('prank-grupo.txt'), 'utf8').trim(); try { fs.unlinkSync(f('prank-grupo.txt')); } catch {} if (g) prankParticipantes(g); }
    if (fs.existsSync(f('prank-enviar.json'))) { let p = null; try { p = JSON.parse(fs.readFileSync(f('prank-enviar.json'), 'utf8')); } catch {} try { fs.unlinkSync(f('prank-enviar.json')); } catch {} if (p) prankEnviar(p); }
    if (fs.existsSync(f('grupos-atualizar.txt'))) { try { fs.unlinkSync(f('grupos-atualizar.txt')); } catch {} buscarGrupos(true); }
    for (const nome of fs.readdirSync(work).filter((x) => /^set-.*\.txt$/.test(x))) {
      try {
        for (const linha of fs.readFileSync(f(nome), 'utf8').split('\n')) {
          const [jid, v] = linha.split('\t'); if (!jid) continue;
          if (jid === '*') { if (v === '0') { db.d.ativos = {}; db.agora(); salvarGrupos(); } } else ligarGrupo(jid, v === '1');
        }
        fs.unlinkSync(f(nome));
      } catch (e) { log('set falhou: ' + e.message); }
    }
    if (fs.existsSync(f('pair.txt'))) {
      const n = fs.readFileSync(f('pair.txt'), 'utf8').replace(/\D/g, ''); fs.unlinkSync(f('pair.txt'));
      if (est.estado === 'expirada' || est.estado === 'recusada') poe({ estado: 'desconectado' });
      pedidoCodigo = n; pedidoQr = false; poe({ erro: null, codigo: null, qr: null, estado: 'conectando' }); if (!sock) abrir();
    }
    if (fs.existsSync(f('qr.txt'))) {
      fs.unlinkSync(f('qr.txt'));
      if (est.estado === 'expirada' || est.estado === 'recusada') poe({ estado: 'desconectado' });
      pedidoCodigo = null; pedidoQr = true; poe({ erro: null, codigo: null, qr: null, estado: 'conectando' }); if (!sock) abrir();
    }
    if (pedidoCodigo && sock && !est.registrado && !pedindo && Date.now() - abertoEm > 1500) {
      // Espera o aperto de mão com o servidor (evento qr) e tenta até 4 vezes: em 4G lento o socket demora a abrir.
      const n = pedidoCodigo, s0 = sock; pedindo = true; let ultimo = '';
      try {
        for (let i = 0; i < 4 && s0 === sock; i++) {
          if (i > 0 || !prontoParaCodigo) { const ate = Date.now() + 8000; while (!prontoParaCodigo && s0 === sock && Date.now() < ate) await sleep(300); }
          try { const c = await s0.requestPairingCode(n); pedidoCodigo = null; poe({ codigo: c, erro: null }); log('código gerado'); return; }
          catch (e) { ultimo = e.message || String(e); log('código falhou (' + (i + 1) + '/4): ' + ultimo); await sleep(2500); }
        }
        pedidoCodigo = null; poe({ erro: 'codigo:' + ultimo.slice(0, 80), estado: 'desconectado' }); fechar();
      } finally { pedindo = false; }
    }
    if (cfg.ligado && est.registrado) abrirSeDeve();
    if (!cfg.ligado && sock && !pedidoCodigo && !est.codigo && est.registrado) { fechar(); poe({ estado: 'desconectado' }); }
  }, 1000);
  setInterval(() => { if (cfg.ligado && sock && est.estado === 'conectado') C.tique().catch((e) => log('tique: ' + e.message)); }, 15000);
  log('motor pronto');
})().catch((e) => log('FALHA ' + e.stack.split('\n').slice(0, 4).join(' | ')));
