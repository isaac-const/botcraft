// Teste: pareamento por código e figurinha. Comando: foto com legenda "s" (ou responder uma foto com "s").
const fs = require('fs'), path = require('path');
const [, , authDir, statusFile, workDir] = process.argv;
const t0 = Date.now();
const log = (m) => { const l = `${new Date().toISOString().slice(11, 19)} ${m}`; console.log(l); try { fs.appendFileSync(statusFile, l + '\n'); } catch {} };
fs.writeFileSync(statusFile, '');
// Android não tem /tmp: o Baileys usa os.tmpdir() para baixar mídia.
process.env.TMPDIR = path.join(workDir, 'tmp');
for (const d of ['in', 'out', 'tmp']) fs.mkdirSync(path.join(workDir, d), { recursive: true });
{ const os = require('os'), tmp = path.join(workDir, 'tmp'); os.tmpdir = () => tmp; require('module').syncBuiltinESMExports(); }
log(`node ${process.version}, tmp ${require('os').tmpdir()}`);
process.on('uncaughtException', (e) => log('ERRO ' + e.stack.split('\n').slice(0, 3).join(' | ')));
process.on('unhandledRejection', (e) => log('REJEIÇÃO ' + (e && e.message)));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const B = await import('@whiskeysockets/baileys');
  const pino = require('pino');
  const { state, saveCreds } = await B.useMultiFileAuthState(authDir);
  let sock, tentativas = 0;

  // O app grava o número em work/pair.txt; o código volta em work/code.txt.
  const pairFile = path.join(workDir, 'pair.txt'), codeFile = path.join(workDir, 'code.txt');
  setInterval(async () => {
    if (!fs.existsSync(pairFile) || !sock) return;
    const n = fs.readFileSync(pairFile, 'utf8').replace(/\D/g, ''); fs.unlinkSync(pairFile);
    if (state.creds.registered) { log('já conectado'); return; }
    try { const c = await sock.requestPairingCode(n); fs.writeFileSync(codeFile, c); log('código gerado'); }
    catch (e) { log('código falhou: ' + e.message); }
  }, 1000);

  async function figurinha(msg, midia) {
    const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6);
    const buf = await B.downloadMediaMessage(midia, 'buffer', {}, { logger: pino({ level: 'silent' }), reuploadRequest: sock.updateMediaMessage });
    fs.writeFileSync(path.join(workDir, 'in', id + '.img'), buf);
    for (let i = 0; i < 40; i++) {
      await sleep(250);
      const o = path.join(workDir, 'out', id + '.webp');
      if (fs.existsSync(o)) { const w = fs.readFileSync(o); fs.unlinkSync(o); await sock.sendMessage(msg.key.remoteJid, { sticker: w }, { quoted: msg }); log('figurinha enviada'); return; }
    }
    log('conversão demorou demais');
  }

  async function aoReceber({ messages, type }) {
    if (type !== 'notify') return;
    for (const msg of messages) {
      try {
        const m = msg.message; if (!m) continue;
        const img = m.imageMessage;
        const texto = (img?.caption || m.conversation || m.extendedTextMessage?.text || '').trim().toLowerCase();
        if (texto !== 's' && texto !== '/s') continue;
        log('comando s recebido');
        if (img) { await figurinha(msg, msg); continue; }
        const ctx = m.extendedTextMessage?.contextInfo;
        if (ctx?.quotedMessage?.imageMessage) {
          await figurinha(msg, { key: { remoteJid: msg.key.remoteJid, id: ctx.stanzaId, participant: ctx.participant }, message: ctx.quotedMessage });
        } else await sock.sendMessage(msg.key.remoteJid, { text: 'Mande uma foto com a legenda s, ou responda uma foto com s.' }, { quoted: msg });
      } catch (e) { log('falha no comando: ' + e.message); }
    }
  }

  const abrir = () => {
    sock = B.makeWASocket({ auth: state, logger: pino({ level: 'silent' }), printQRInTerminal: false, browser: B.Browsers.ubuntu('Chrome') });
    sock.ev.on('creds.update', saveCreds);
    sock.ev.on('messages.upsert', aoReceber);
    sock.ev.on('connection.update', (u) => {
      if (u.connection) log('conexão: ' + u.connection);
      if (u.connection === 'open') { tentativas = 0; log('CONECTADO como ' + (sock.user?.id || '?').split(':')[0].replace(/(\d{4})$/, '••••')); }
      if (u.connection === 'close') {
        const c = u.lastDisconnect?.error?.output?.statusCode; log('fechou, código ' + c);
        if (c === B.DisconnectReason.loggedOut) { log('sessão encerrada: apague os dados do app para conectar de novo'); return; }
        setTimeout(abrir, c === B.DisconnectReason.restartRequired ? 500 : 3000 + 3000 * Math.min(tentativas++, 6));
      }
    });
  };
  abrir();
  setInterval(() => log(`vivo há ${Math.round((Date.now() - t0) / 1000)} s, ${Math.round(process.memoryUsage().rss / 1048576)} MB`), 300000);
})().catch((e) => log('FALHA ' + e.stack.split('\n').slice(0, 4).join(' | ')));
