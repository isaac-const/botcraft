// Teste de viabilidade: conecta o Baileys sem conta e registra o que acontece.
// Não pede código de pareamento: isso exige um número real.
const fs = require('fs');
const [, , authDir, statusFile] = process.argv;
const t0 = Date.now();
const log = (m) => { const l = `${new Date().toISOString().slice(11, 19)} ${m}`; console.log(l); try { fs.appendFileSync(statusFile, l + '\n'); } catch {} };
fs.writeFileSync(statusFile, '');
log(`node ${process.version} ${process.platform}/${process.arch}`);
process.on('uncaughtException', (e) => log('ERRO ' + e.stack.split('\n').slice(0, 3).join(' | ')));
process.on('unhandledRejection', (e) => log('REJEIÇÃO ' + (e && e.message)));
(async () => {
  const B = await import('@whiskeysockets/baileys');
  log('baileys carregado');
  const pino = require('pino');
  const { state } = await B.useMultiFileAuthState(authDir);
  let sock, tentativas = 0;
  const abrir = () => {
    sock = B.makeWASocket({ auth: state, logger: pino({ level: 'silent' }), printQRInTerminal: false });
    sock.ev.on('connection.update', (u) => {
      if (u.connection) log('conexão: ' + u.connection);
      if (u.qr) log(`QR recebido (${u.qr.length} caracteres): o servidor aceitou a conexão`);
      if (u.connection === 'close') { const c = u.lastDisconnect?.error?.output?.statusCode; log('fechou, código ' + c); setTimeout(abrir, 5000 + 5000 * Math.min(tentativas++, 6)); }
    });
  };
  abrir();
  setInterval(() => log(`vivo há ${Math.round((Date.now() - t0) / 1000)} s, memória ${Math.round(process.memoryUsage().rss / 1048576)} MB`), 60000);
})().catch((e) => log('FALHA ' + e.stack.split('\n').slice(0, 4).join(' | ')));
