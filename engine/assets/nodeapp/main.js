// Motor do BotCraft: Baileys dentro do app. Conversa com o Kotlin só por arquivos em work/:
//   cfg.json (Kotlin -> Node): prefixo, ligado, silêncio, limite, comandos
//   pair.txt / sair.txt (Kotlin -> Node): pedidos do usuário
//   estado.json (Node -> Kotlin): estado, código de pareamento, número, uso recente
//   in/ e out/: imagens para o Kotlin virar WebP 512x512
const fs = require('fs'), path = require('path'), os = require('os');
const base = process.argv[2];
const authDir = path.join(base, 'auth'), work = path.join(base, 'work'), tmp = path.join(work, 'tmp');
for (const d of ['in', 'out', 'tmp']) fs.mkdirSync(path.join(work, d), { recursive: true });
os.tmpdir = () => tmp; require('module').syncBuiltinESMExports(); // Android não tem /tmp
const f = (n) => path.join(work, n);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const log = (m) => console.log(`${new Date().toISOString().slice(11, 19)} ${m}`);
process.on('uncaughtException', (e) => log('ERRO ' + e.stack.split('\n').slice(0, 3).join(' | ')));
process.on('unhandledRejection', (e) => log('REJEIÇÃO ' + (e && e.message)));

let cfg = { prefixo: '!', ligado: false, silencio: false, de: '22:00', ate: '07:00', limite: 0, comandos: [] }, cfgM = 0;
const est = { estado: 'desconectado', registrado: false, codigo: null, numero: null, erro: null, usos: [] };
const salvar = () => { try { fs.writeFileSync(f('estado.tmp'), JSON.stringify(est)); fs.renameSync(f('estado.tmp'), f('estado.json')); } catch {} };
const poe = (p) => { Object.assign(est, p); salvar(); };
const lerCfg = () => { try { const m = fs.statSync(f('cfg.json')).mtimeMs; if (m !== cfgM) { cfgM = m; cfg = { ...cfg, ...JSON.parse(fs.readFileSync(f('cfg.json'), 'utf8')) }; } } catch {} };

(async () => {
  const B = await import('@whiskeysockets/baileys');
  const pino = require('pino');
  let auth, sock = null, tentativas = 0, abrindo = false, pedidoCodigo = null, abertoEm = 0, pedindo = false, prontoParaCodigo = false, reabrir = false;
  const carregarAuth = async () => { auth = await B.useMultiFileAuthState(authDir); est.registrado = !!auth.state.creds.registered; };
  await carregarAuth(); salvar();
  const grupos = new Map(), contagem = new Map();

  const silencioAgora = () => {
    if (!cfg.silencio) return false;
    const n = new Date(), a = n.getHours() * 60 + n.getMinutes(), h = (s) => { const [x, y] = s.split(':').map(Number); return x * 60 + y; };
    const d = h(cfg.de), t = h(cfg.ate);
    return d <= t ? a >= d && a < t : a >= d || a < t;
  };
  const achar = (nome) => cfg.comandos.find((c) => c.aliases.includes(nome));

  async function figurinha(msg, midia) {
    const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6);
    const buf = await B.downloadMediaMessage(midia, 'buffer', {}, { logger: pino({ level: 'silent' }), reuploadRequest: sock.updateMediaMessage });
    fs.writeFileSync(path.join(work, 'in', id + '.img'), buf);
    for (let i = 0; i < 60; i++) {
      await sleep(250);
      const o = path.join(work, 'out', id + '.webp');
      if (fs.existsSync(o)) { const w = fs.readFileSync(o); fs.unlinkSync(o); await sock.sendMessage(msg.key.remoteJid, { sticker: w }, { quoted: msg }); return true; }
    }
    return false;
  }

  async function aoReceber({ messages, type }) {
    if (type !== 'notify' || !cfg.ligado) return;
    for (const msg of messages) {
      try {
        const m = msg.message; if (!m) continue;
        const img = m.imageMessage;
        const texto = (img?.caption || m.conversation || m.extendedTextMessage?.text || '').trim().toLowerCase();
        if (!texto.startsWith(cfg.prefixo)) continue;
        const cmd = achar(texto.slice(cfg.prefixo.length).split(/\s+/)[0]);
        if (!cmd || !cmd.on || cmd.k !== 's') continue; // só a figurinha simples existe por enquanto
        if (silencioAgora()) continue;
        const jid = msg.key.remoteJid, grupo = B.isJidGroup(jid), quem = msg.key.participant || jid;
        let onde = '';
        if (grupo) {
          let meta = grupos.get(jid);
          if (!meta || Date.now() - meta.t > 600000) { meta = { t: Date.now(), m: await sock.groupMetadata(jid) }; grupos.set(jid, meta); }
          onde = meta.m.subject;
          if (cmd.admin && !msg.key.fromMe) { const p = meta.m.participants.find((x) => x.id === quem || x.phoneNumber === quem); if (!p?.admin) continue; }
        }
        if (cfg.limite > 0) {
          const chave = quem + new Date().toDateString(); const n = (contagem.get(chave) || 0) + 1; contagem.set(chave, n);
          if (n > cfg.limite) { await sock.sendMessage(jid, { text: 'Limite de figurinhas de hoje atingido.' }, { quoted: msg }); continue; }
        }
        let ok = false;
        const ctx = m.extendedTextMessage?.contextInfo;
        if (img) ok = await figurinha(msg, msg);
        else if (ctx?.quotedMessage?.imageMessage) ok = await figurinha(msg, { key: { remoteJid: jid, id: ctx.stanzaId, participant: ctx.participant }, message: ctx.quotedMessage });
        else { await sock.sendMessage(jid, { text: 'Mande uma foto com a legenda ' + cfg.prefixo + cmd.aliases[0] + ', ou responda uma foto com ' + cfg.prefixo + cmd.aliases[0] + '.' }, { quoted: msg }); continue; }
        if (ok) { est.usos = [{ t: Date.now(), k: cmd.k, onde }, ...est.usos].slice(0, 10); salvar(); log('figurinha enviada'); } else log('conversão demorou demais');
      } catch (e) { log('falha no comando: ' + e.message); }
    }
  }

  function abrir() {
    if (sock || abrindo) return; abrindo = true; abertoEm = Date.now();
    const s = B.makeWASocket({ auth: auth.state, logger: pino({ level: 'silent' }), printQRInTerminal: false, browser: B.Browsers.ubuntu('Chrome') });
    sock = s; abrindo = false; prontoParaCodigo = false; reabrir = false;
    s.ev.on('creds.update', async () => { await auth.saveCreds(); est.registrado = !!auth.state.creds.registered; salvar(); });
    s.ev.on('messages.upsert', aoReceber);
    s.ev.on('connection.update', async (u) => {
      if (s !== sock) return;
      if (u.qr) prontoParaCodigo = true;
      if (u.connection === 'connecting') poe({ estado: tentativas > 0 ? 'reconectando' : 'conectando' });
      if (u.connection === 'open') { tentativas = 0; pedidoCodigo = null; poe({ estado: 'conectado', codigo: null, erro: null, registrado: true, numero: '+' + (s.user?.id || '').split(':')[0].split('@')[0].replace(/\d(?=\d{4})/g, '•') }); log('conectado'); }
      if (u.connection === 'close') {
        sock = null; const c = u.lastDisconnect?.error?.output?.statusCode; log('fechou ' + c);
        if (c === B.DisconnectReason.loggedOut) { const estava = est.registrado; await limparSessao(); pedidoCodigo = null; poe(estava ? { estado: 'expirada', codigo: null, numero: null } : { estado: 'desconectado', codigo: null, erro: 'codigo' }); return; }
        if (c === 405 || c === B.DisconnectReason.forbidden) { poe({ estado: 'recusada' }); return; }
        if (c !== B.DisconnectReason.restartRequired && !cfg.ligado && !pedidoCodigo) { poe({ estado: 'desconectado' }); return; }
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
    if (fs.existsSync(f('sair.txt'))) {
      fs.unlinkSync(f('sair.txt'));
      try { await sock?.logout(); } catch {} fechar(); await limparSessao(); pedidoCodigo = null; poe({ estado: 'desconectado', codigo: null, numero: null, erro: null });
    }
    if (fs.existsSync(f('pair.txt'))) {
      const n = fs.readFileSync(f('pair.txt'), 'utf8').replace(/\D/g, ''); fs.unlinkSync(f('pair.txt'));
      if (est.estado === 'expirada' || est.estado === 'recusada') poe({ estado: 'desconectado' });
      pedidoCodigo = n; poe({ erro: null, codigo: null, estado: 'conectando' }); if (!sock) abrir();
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
  log('motor pronto');
})().catch((e) => log('FALHA ' + e.stack.split('\n').slice(0, 4).join(' | ')));
