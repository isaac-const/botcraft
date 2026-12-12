// Comandos do BotCraft. Cada função recebe o contexto da mensagem e responde pelo socket.
const fs = require('fs'), path = require('path');
const PALAVRAS = require('./palavras.js');
const { enviarFigurinhaComAudio } = require('./figaudio.js');
const { comPacote } = require('./exif.js');
const { baixarLink, achaLink, Aviso } = require('./dl.js');
const I = require('./i18n.js');

const norm = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
const pick = (a) => a[Math.floor(Math.random() * a.length)];
const idDe = (j) => (j || '').split(':')[0].split('@')[0];
const arroba = (j) => '@' + idDe(j);
const hoje = () => { const n = new Date(); return `${n.getFullYear()}-${String(n.getMonth() + 1).padStart(2, '0')}-${String(n.getDate()).padStart(2, '0')}`; };
const nivelDe = (xp) => Math.floor(Math.sqrt(xp / 50));
const barra = (p, n = 10) => '█'.repeat(Math.round(p * n)) + '░'.repeat(n - Math.round(p * n));

const SHIP = [0, 30, 50, 70, 90]; // limites das cinco frases bot.ship0..4
const SEP = /\s*,\s*|\s+(?:ou|or|o|oder|oppure|atau|या|أو|или)\s+/i; // separador de opções (sorteio, escolher)

module.exports = (env) => {
  const { B, pino, db, cfg, sock, work, sleep, log, enviado } = env;
  const logger = pino({ level: 'silent' });
  const lg = () => (cfg().idioma || 'pt'), T = (k, v) => I.T(lg(), k, v), N = (c, k) => c.pre + I.nome(lg(), k), U = (c) => c.pre + c.nome;
  const metas = new Map(), contagem = new Map(), apostou = new Map();

  async function meta(jid) {
    let m = metas.get(jid);
    if (!m || Date.now() - m.t > 600000) { m = { t: Date.now(), m: await sock().groupMetadata(jid) }; metas.set(jid, m); }
    return m.m;
  }
  const ehAdmin = (m, quem) => !!m.participants.find((x) => (x.id === quem || x.phoneNumber === quem || x.lid === quem) && x.admin);
  // Quem é o alvo do comando: a pessoa marcada ou a dona da mensagem respondida. Devolve o participante do grupo, ou null.
  const idsDe = (p) => [p.id, p.lid, p.phoneNumber].filter(Boolean).map(idDe);
  const acharP = (m, j) => m.participants.find((p) => idsDe(p).includes(idDe(j)));
  const euIds = () => [sock().user?.id, sock().user?.lid].filter(Boolean).map(idDe);
  const souEu = (p) => idsDe(p).some((x) => euIds().includes(x));
  const canon = (m, j) => acharP(m, j)?.id || j;
  const esquecer = (jid) => metas.delete(jid);
  async function alvo(c) {
    const ctx = c.msg.message.extendedTextMessage?.contextInfo, m = await meta(c.jid);
    for (const j of [...(c.mencionados || []), ctx?.participant]) { const p = j && acharP(m, j); if (p) return p; }
    return null;
  }
  async function enviar(jid, conteudo, opc) { const r = await sock().sendMessage(jid, conteudo, opc); if (r?.key?.id) enviado(r.key.id); return r; }
  const fim = async (v, c, texto, mencoes) => { await resp(c, texto, mencoes); return v; };
  const reagir = (c, t) => sock().sendMessage(c.jid, { react: { text: t, key: c.msg.key } }).catch(() => {});
  const resp = (c, texto, mencoes = []) => enviar(c.jid, { text: texto, mentions: mencoes }, { quoted: c.msg });

  // ---- mídia: baixa e (para figurinha/foto) manda o Kotlin converter ----
  function achar(c, tipo) {
    const m = c.msg.message, ctx = m.extendedTextMessage?.contextInfo || m.imageMessage?.contextInfo;
    if (m[tipo]) return c.msg;
    const q = ctx?.quotedMessage;
    if (q?.[tipo]) return { key: { remoteJid: c.jid, id: ctx.stanzaId, participant: ctx.participant }, message: q };
    return null;
  }
  const baixar = (msg) => B.downloadMediaMessage(msg, 'buffer', {}, { logger, reuploadRequest: sock().updateMediaMessage });
  async function converter(buf, modo) {
    const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6), ent = path.join(work, 'in');
    fs.writeFileSync(path.join(ent, id + '.part'), buf); fs.renameSync(path.join(ent, id + '.part'), path.join(ent, id + '.' + modo));
    const ext = modo === 'midia' ? 'png' : 'webp', o = path.join(work, 'out', id + '.' + ext);
    for (let i = 0; i < 150; i++) {
      await sleep(100);
      if (fs.existsSync(o)) { const w = fs.readFileSync(o); fs.unlinkSync(o); return ext === 'webp' ? comPacote(w) : w; }
    }
    return null;
  }
  async function figurinha(c) {
    const alvo = achar(c, 'imageMessage');
    if (!alvo) return fim(false, c, T('figUso', { c: U(c) }));
    const w = await converter(await baixar(alvo), c.cmd.k);
    if (!w) { log('conversão demorou demais'); return false; }
    await enviar(c.jid, { sticker: w }, { quoted: c.msg }); return true;
  }

  // !sa (proporção), !fsa (amassa), !csa (corta): vídeo ou gif vira figurinha animada, com o áudio do vídeo embutido.
  async function figurinhaAudio(c) {
    const alvo = achar(c, 'videoMessage');
    if (!alvo) return fim(false, c, T('vidUso', { c: U(c) }));
    if ((alvo.message.videoMessage.seconds || 0) > 60) return fim(false, c, T('vidLongo'));
    const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6), ent = path.join(work, 'in'), sai = path.join(work, 'out');
    fs.writeFileSync(path.join(ent, id + '.part'), await baixar(alvo)); fs.renameSync(path.join(ent, id + '.part'), path.join(ent, id + '.' + c.cmd.k));
    const arq = (e) => path.join(sai, id + '.' + e);
    let r = null;
    for (let i = 0; i < 2400 && !r; i++) { await sleep(200); if (fs.existsSync(arq('fim'))) r = JSON.parse(fs.readFileSync(arq('fim'), 'utf8')); }
    const limpar = () => { for (const e of ['fim', 'webp', 'ogg']) try { fs.unlinkSync(arq(e)); } catch {} };
    if (!r || !r.ok) { log('figurinha com áudio: ' + (r ? r.erro : 'demorou demais')); limpar(); return fim(false, c, T('vidFalhou') + ' (' + (r ? r.erro : 'timeout') + ')'); }
    const webp = comPacote(fs.readFileSync(arq('webp'))), ogg = r.audio ? fs.readFileSync(arq('ogg')) : null; limpar();
    log(`figurinha animada em ${r.ms || '?'} ms (quadros ${r.msq || '?'} ms): webp ${webp.length} B, áudio ${ogg ? ogg.length + ' B' : 'nenhum (vídeo sem som)'}`);
    try {
      if (ogg) { const id = await enviarFigurinhaComAudio(B, sock(), c.jid, webp, ogg, r.s); log('figurinha com áudio enviada ' + id); }
      else await enviar(c.jid, { sticker: webp }, { quoted: c.msg }); // vídeo sem som: vai só a figurinha animada
    } catch (e) {
      log('envio com áudio falhou, mando sem áudio: ' + (e && e.stack ? e.stack.split('\n').slice(0, 4).join(' | ') : e));
      await enviar(c.jid, { sticker: webp }, { quoted: c.msg });
    }
    return true;
  }

  const H = {
    s: figurinha, fs: figurinha, cs: figurinha, sa: figurinhaAudio, fsa: figurinhaAudio, csa: figurinhaAudio,
    async midia(c) {
      const alvo = achar(c, 'stickerMessage');
      if (!alvo) return fim(false, c, T('midiaUso', { c: U(c) }));
      const p = await converter(await baixar(alvo), 'midia');
      if (!p) return false;
      await enviar(c.jid, { image: p }, { quoted: c.msg }); return true;
    },
    // !dl: baixa o vídeo de um link (YouTube, TikTok, X, Reddit ou Instagram) e manda no chat.
    async dl(c) {
      const m = c.msg.message, q = (m.extendedTextMessage?.contextInfo || m.imageMessage?.contextInfo || m.videoMessage?.contextInfo)?.quotedMessage;
      const url = achaLink(c.args) || achaLink(q?.conversation || q?.extendedTextMessage?.text || q?.imageMessage?.caption || q?.videoMessage?.caption);
      if (!url) return fim(false, c, T('dlUso', { c: U(c) }));
      try {
        const r = await baixarLink(url, log, async (video, audio) => { // Reddit: o celular junta vídeo e áudio
          const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6), tmp = path.join(work, 'tmp'), sai = path.join(work, 'out');
          fs.mkdirSync(tmp, { recursive: true });
          const pv = path.join(tmp, id + '-v.bin'), pa = path.join(tmp, id + '-a.bin'), ent = path.join(work, 'in');
          fs.writeFileSync(pv, video); fs.writeFileSync(pa, audio);
          fs.writeFileSync(path.join(ent, id + '.part'), pv + '\n' + pa); fs.renameSync(path.join(ent, id + '.part'), path.join(ent, id + '.mux'));
          try {
            for (let i = 0; i < 120; i++) { // até 2 minutos
              await sleep(500);
              if (fs.existsSync(path.join(sai, id + '.mp4'))) return fs.readFileSync(path.join(sai, id + '.mp4'));
              if (fs.existsSync(path.join(sai, id + '.err'))) throw new Error(fs.readFileSync(path.join(sai, id + '.err'), 'utf8'));
            }
            throw new Error('demorou demais');
          } finally { for (const f of [pv, pa, path.join(sai, id + '.mp4'), path.join(sai, id + '.err')]) try { fs.unlinkSync(f); } catch {} }
        });
        const grande = r.buffer.length > 15 * 1024 * 1024; // o WhatsApp recusa vídeo comum acima de uns 16 MB: vai como documento
        if (grande) await enviar(c.jid, { document: r.buffer, mimetype: 'video/mp4', fileName: r.nome, caption: r.titulo.slice(0, 200) }, { quoted: c.msg });
        else await enviar(c.jid, { video: r.buffer, mimetype: 'video/mp4', caption: r.titulo.slice(0, 200) }, { quoted: c.msg });
        return true;
      } catch (e) {
        if (e instanceof Aviso) return fim(false, c, T(e.message));
        log('dl falhou: ' + (e && e.stack ? e.stack.split('\n').slice(0, 3).join(' | ') : e));
        return fim(false, c, T('dlFalhou'));
      }
    },
    // !t: transcreve um áudio (responda o áudio com o comando). Roda no celular, com o Whisper.
    async t(c) {
      const alvo = achar(c, 'audioMessage') || achar(c, 'videoMessage');
      if (!alvo) return fim(false, c, T('tUso', { c: U(c) }));
      const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6), ent = path.join(work, 'in'), sai = path.join(work, 'out');
      try {
        fs.writeFileSync(path.join(ent, id + '.part'), await baixar(alvo)); fs.renameSync(path.join(ent, id + '.part'), path.join(ent, id + '.t'));
        let texto = null, erro = null;
        for (let i = 0; i < 900 && texto === null && !erro; i++) { // até 15 minutos (a primeira vez inclui o download do modelo)
          await sleep(1000);
          if (fs.existsSync(path.join(sai, id + '.txt'))) texto = fs.readFileSync(path.join(sai, id + '.txt'), 'utf8').trim();
          else if (fs.existsSync(path.join(sai, id + '.err'))) erro = fs.readFileSync(path.join(sai, id + '.err'), 'utf8');
        }
        for (const e of ['txt', 'err']) try { fs.unlinkSync(path.join(sai, id + '.' + e)); } catch {}
        if (erro || texto === null) { log('transcrição: ' + (erro || 'demorou demais')); return fim(false, c, erro === 'sem áudio' ? T('tSemAudio') : T('tFalhou')); }
        return fim(!!texto, c, texto ? T('tTitulo', { texto }) : T('tVazio'));
      } catch (e) { log('transcrição falhou: ' + (e && e.message)); return fim(false, c, T('tFalhou2')); }
    },
    async traduzir(c) {
      let alvo = lg(), resto = c.args;
      const m = resto.match(/^([a-z]{2}(?:-[a-zA-Z]{2})?)(?:\s+|$)/);
      if (m) { alvo = m[1]; resto = resto.slice(m[0].length); }
      const q = c.msg.message.extendedTextMessage?.contextInfo?.quotedMessage;
      const texto = (resto || q?.conversation || q?.extendedTextMessage?.text || q?.imageMessage?.caption || '').trim();
      if (!texto) return fim(false, c, T('trUso', { c: U(c) }));
      const g = async () => { const j = await (await fetch('https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=' + encodeURIComponent(alvo) + '&q=' + encodeURIComponent(texto), { signal: AbortSignal.timeout(10000) })).json(); return [j[0].map((x) => x[0]).join(''), j[2]]; };
      const mm = async () => { const j = await (await fetch('https://api.mymemory.translated.net/get?langpair=Autodetect|' + encodeURIComponent(alvo) + '&q=' + encodeURIComponent(texto.slice(0, 450)), { signal: AbortSignal.timeout(10000) })).json(); if (j.responseStatus !== 200) throw new Error('mm'); return [j.responseData.translatedText, j.responseData.detectedLanguage]; };
      for (const f of [g, mm]) {
        try { const [t, de] = await f(); await resp(c, `🌐 ${de || '?'} → ${alvo}\n${t}`); return true; } catch (e) { log('tradução: ' + e.message); }
      }
      await resp(c, T('trFalhou')); return false;
    },
    // !ping: mede quanto o WhatsApp leva para entregar a resposta e diz há quanto tempo o bot está no ar.
    async ping(c) {
      const t0 = Date.now(), r = await resp(c, '🏓 Pong!'), ms = Date.now() - t0, up = Math.floor(process.uptime());
      const dur = up < 60 ? up + ' s' : up < 3600 ? Math.floor(up / 60) + ' min' : up < 86400 ? Math.floor(up / 3600) + ' h ' + Math.floor(up % 3600 / 60) + ' min' : Math.floor(up / 86400) + ' d ' + Math.floor(up % 86400 / 3600) + ' h';
      const texto = T('pong', { ms, t: dur });
      try { await sock().sendMessage(c.jid, { text: texto, edit: r.key }); } catch { await resp(c, texto); }
      return true;
    },
    async menu(c) { await resp(c, cfg().menu || T('menuVazio')); return true; },
    async lembretes(c) {
      const m = c.args.match(/^(?:(\d+)\s*(s|m|min|h|d)|(\d{1,2}):(\d{2}))\s+(.+)/is);
      if (!m) return fim(false, c, T('lembUso', { c: U(c) }));
      let quando;
      if (m[1]) quando = Date.now() + +m[1] * { s: 1e3, m: 6e4, min: 6e4, h: 36e5, d: 864e5 }[m[2]];
      else { const d = new Date(); d.setHours(+m[3], +m[4], 0, 0); if (d.getTime() <= Date.now()) d.setDate(d.getDate() + 1); quando = d.getTime(); }
      if (quando - Date.now() < 5000) return fim(false, c, T('lembMin'));
      db.d.lemb.push({ jid: c.jid, quando, texto: m[5].trim(), quem: c.quem }); db.salvar();
      const h = new Date(quando);
      const hora = `${String(h.getHours()).padStart(2, '0')}:${String(h.getMinutes()).padStart(2, '0')}`;
      await resp(c, h.toDateString() !== new Date().toDateString() ? T('lembOkDia', { hora, dia: h.getDate() + '/' + (h.getMonth() + 1) }) : T('lembOk', { hora })); return true;
    },

    async sorteio(c) {
      const a = c.args.trim();
      if (a) { const l = a.split(SEP).filter(Boolean); await resp(c, T('sorteado', { x: pick(l.length > 1 ? l : a.split(/\s+/)) })); return true; }
      if (!c.grupo) return fim(false, c, T('sorteioUso', { c: U(c) }));
      const p = await pessoas(c); const x = pick(p);
      await resp(c, T('sorteadoGrupo', { x: arroba(x) }), [x]); return true;
    },
    async ship(c) {
      let alvo = c.mencionados.slice(0, 2);
      if (alvo.length === 1) alvo = [c.quem, alvo[0]];
      if (!alvo.length) { if (!c.grupo) return fim(false, c, T('shipUso', { c: U(c) })); const p = await pessoas(c); const a = pick(p); alvo = [a, pick(p.filter((x) => x !== a).length ? p.filter((x) => x !== a) : p)]; }
      const chave = alvo.map(idDe).sort().join('+'); let h = 0; for (const ch of chave) h = (h * 31 + ch.charCodeAt(0)) % 101;
      const msg = T('ship' + SHIP.map((min, i) => (h >= min ? i : -1)).reduce((a, b) => Math.max(a, b)));
      await resp(c, `💘 ${arroba(alvo[0])} + ${arroba(alvo[1])}\n${barra(h / 100)} ${h}%\n${msg}`, alvo); return true;
    },
    // !aleatorio: escolhe uma pessoa do grupo ao acaso.
    async aleatorio(c) {
      if (!c.grupo) return fim(false, c, T('aleatorioSo'));
      const x = pick(await pessoas(c));
      await resp(c, T('aleatorio', { x: arroba(x) }), [x]); return true;
    },
    // !roleta a, b, c: o app desenha uma roleta girando (figurinha animada) e o bot diz onde ela parou.
    async roleta(c) {
      const vistos = new Set(), itens = [];
      for (const x of c.args.split(SEP).map((v) => v.trim().slice(0, 30)).filter(Boolean)) { const k = norm(x); if (!vistos.has(k)) { vistos.add(k); itens.push(x); } }
      if (itens.length < 2) return fim(false, c, T('roletaUso', { c: U(c) }));
      if (itens.length > 12) return fim(false, c, T('roletaMuitos'));
      const i = Math.floor(Math.random() * itens.length);
      const id = Date.now() + '-' + Math.random().toString(36).slice(2, 6), ent = path.join(work, 'in'), sai = path.join(work, 'out');
      fs.writeFileSync(path.join(ent, id + '.part'), JSON.stringify({ itens, i })); fs.renameSync(path.join(ent, id + '.part'), path.join(ent, id + '.rol'));
      let r = null;
      for (let k = 0; k < 160 && !r; k++) { await sleep(250); if (fs.existsSync(path.join(sai, id + '.fim'))) r = JSON.parse(fs.readFileSync(path.join(sai, id + '.fim'), 'utf8')); }
      if (r && r.ok) { const w = path.join(sai, id + '.webp'); try { await enviar(c.jid, { sticker: comPacote(fs.readFileSync(w)) }, { quoted: c.msg }); } catch (e) { log('roleta: figurinha falhou: ' + e.message); } try { fs.unlinkSync(w); } catch {} }
      else log('roleta: ' + (r ? r.erro : 'demorou demais'));
      try { fs.unlinkSync(path.join(sai, id + '.fim')); } catch {}
      await resp(c, T('roletaResultado', { x: itens[i] })); return true;
    },
    async dado(c) { const n = Math.min(1000, Math.max(2, parseInt(c.args) || 6)); await resp(c, `🎲 d${n}: *${1 + Math.floor(Math.random() * n)}*`); return true; },
    async moeda(c) { await resp(c, '🪙 ' + T(Math.random() < 0.5 ? 'cara' : 'coroa')); return true; },

    async saldo(c) { const e = eco(c); await resp(c, T('saldo', { x: arroba(c.quem), n: e.saldo }) + (e.seq > 1 ? T('seq', { n: e.seq }) : ''), [c.quem]); return true; },
    async diaria(c) {
      const e = eco(c), h = hoje();
      if (e.ultima === h) return fim(true, c, T('diariaJa'));
      const ontem = new Date(); ontem.setDate(ontem.getDate() - 1);
      e.seq = e.ultima === dataStr(ontem) ? e.seq + 1 : 1; e.ultima = h;
      const v = 100 + 10 * Math.min(e.seq - 1, 10); e.saldo += v; db.salvar();
      await resp(c, T('diaria', { v, s: e.saldo }) + (e.seq > 1 ? T('seq', { n: e.seq }) : '')); return true;
    },
    async ranking(c) {
      const l = Object.entries(db.g(c.escopo).eco).sort((a, b) => b[1].saldo - a[1].saldo).slice(0, 10);
      if (!l.length) return fim(true, c, T('rankVazio', { c: N(c, 'diaria') }));
      await resp(c, T('rankTitulo') + '\n' + l.map(([id, u], i) => `${i + 1}. ${u.nome || '@' + id} · ${u.saldo}`).join('\n')); return true;
    },
    async apostas(c) {
      const e = eco(c), a = c.args.trim().toLowerCase();
      const v = I.TUDO().includes(a) ? e.saldo : parseInt(a);
      if (!(v > 0)) return fim(false, c, T('apostaUso', { c: U(c) }));
      if (v > e.saldo) return fim(false, c, T('apostaPouco', { n: e.saldo, c: N(c, 'diaria') }));
      const k = c.escopo + c.quemId, ult = apostou.get(k) || 0;
      if (Date.now() - ult < 8000) return fim(false, c, T('apostaCalma'));
      apostou.set(k, Date.now());
      const ganhou = Math.random() < 0.45; e.saldo += ganhou ? v : -v; db.salvar();
      await resp(c, ganhou ? T('apostaGanhou', { v, s: e.saldo }) : T('apostaPerdeu', { v, s: e.saldo })); return true;
    },
    // !blackjack 50 (e depois !pedir, !parar ou !dobrar): partida contra a banca com as moedas do grupo. Fica salva até acabar (30 min sem jogar devolve a aposta).
    async blackjack(c) {
      const acao = I.apelidos('bjpedir').includes(c.nome) ? 'pedir' : I.apelidos('bjparar').includes(c.nome) ? 'parar' : I.apelidos('bjdobrar').includes(c.nome) ? 'dobrar' : 'novo';
      const e = eco(c), jogos = (db.g(c.escopo).bj ||= {});
      let j = jogos[c.quemId];
      if (j && Date.now() - j.t > 30 * 60e3) { e.saldo += j.b; delete jogos[c.quemId]; j = null; db.salvar(); }
      if (acao === 'novo') {
        if (j) return bjMesa(c, j, false);
        const a = c.args.trim().toLowerCase(), v = I.TUDO().includes(a) ? e.saldo : parseInt(a);
        if (!(v > 0)) return fim(false, c, T('apostaUso', { c: U(c) }));
        if (v > e.saldo) return fim(false, c, T('apostaPouco', { n: e.saldo, c: N(c, 'diaria') }));
        const bar = baralho(); e.saldo -= v;
        j = jogos[c.quemId] = { b: v, j: [bar.pop(), bar.pop()], d: [bar.pop(), bar.pop()], bar, t: Date.now() };
        db.salvar();
        return pontos(j.j) === 21 ? bjFim(c, j, e) : bjMesa(c, j, false);
      }
      if (!j) return fim(false, c, T('bjSem', { c: N(c, 'blackjack') }));
      j.t = Date.now();
      if (acao === 'dobrar') {
        if (j.j.length !== 2 || e.saldo < j.b) return fim(false, c, T('bjDobrarNao'));
        e.saldo -= j.b; j.b *= 2; j.j.push(j.bar.pop()); return bjFim(c, j, e);
      }
      if (acao === 'pedir') { j.j.push(j.bar.pop()); db.salvar(); return pontos(j.j) >= 21 ? bjFim(c, j, e) : bjMesa(c, j, false); }
      return bjFim(c, j, e);
    },
    async termo(c) {
      const t = db.d.termo, h = hoje();
      if (t.dia !== h) { t.dia = h; t.jog = {}; t.lista = ['pt', 'es'].includes(lg()) ? lg() : 'en'; } // a lista do dia fica fixa, mesmo se o idioma mudar
      const PAL = PALAVRAS[t.lista] || PALAVRAS.pt;
      const dias = Math.floor(new Date().setHours(12, 0, 0, 0) / 864e5), segredo = PAL[(dias * 37 + 11) % PAL.length];
      const j = (t.jog[c.quemId] ||= { t: [], fim: false });
      const tela = () => j.t.map((p) => `${avaliar(segredo, p)} ${p.toUpperCase()}`).join('\n');
      const palpite = norm(c.args.trim());
      if (!palpite) {
        await resp(c, T('termoAjuda', { c: U(c) }) + (j.t.length ? '\n' + tela() + (j.fim ? '' : '\n' + T('tentativas', { n: j.t.length })) : '')); return true;
      }
      if (j.fim) return fim(true, c, T('termoFim') + '\n\n' + tela());
      if (!/^[a-z]{5}$/.test(palpite)) return fim(false, c, T('termo5'));
      j.t.push(palpite);
      let extra = '';
      if (palpite === segredo) { j.fim = true; const e = eco(c); e.saldo += 50; extra = '\n' + T('termoAcertou', { n: j.t.length }); }
      else if (j.t.length >= 6) { j.fim = true; extra = '\n' + T('termoPerdeu', { x: segredo.toUpperCase() }); }
      else extra = '\n' + T('tentativas', { n: j.t.length });
      db.salvar(); await resp(c, tela() + extra); return true;
    },
  };

  // ---- blackjack ----
  const NAIPES = ['♠', '♥', '♦', '♣'], FACES = ['A', '2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K'];
  function baralho() { const d = []; for (const n of NAIPES) for (let v = 0; v < 13; v++) d.push({ v, n }); for (let i = d.length - 1; i > 0; i--) { const k = Math.floor(Math.random() * (i + 1)); [d[i], d[k]] = [d[k], d[i]]; } return d; }
  const carta = (x) => FACES[x.v] + x.n;
  function pontos(m) { let t = 0, as = 0; for (const x of m) { if (x.v === 0) { as++; t += 11; } else t += Math.min(10, x.v + 1); } while (t > 21 && as > 0) { t -= 10; as--; } return t; }
  async function bjMesa(c, j, fimJogo, linha) {
    const banca = fimJogo ? j.d.map(carta).join(' ') + ` (${pontos(j.d)})` : carta(j.d[0]) + ' ❓';
    const opc = !fimJogo && j.j.length === 2 && eco(c).saldo >= j.b ? T('bjOpcoesD', { p: N(c, 'bjpedir'), s: N(c, 'bjparar'), d: N(c, 'bjdobrar') }) : !fimJogo ? T('bjOpcoes', { p: N(c, 'bjpedir'), s: N(c, 'bjparar') }) : '';
    await resp(c, T('bjMesa', { u: arroba(c.quem), b: j.b, j: j.j.map(carta).join(' '), pj: pontos(j.j), d: banca }) + '\n' + (linha || opc), [c.quem]); return true;
  }
  /** Banca joga (até 17) e a partida acaba: paga, empata ou cobra a aposta. */
  async function bjFim(c, j, e) {
    const pj = pontos(j.j), natural = j.j.length === 2 && pj === 21;
    if (pj <= 21) while (pontos(j.d) < 17) j.d.push(j.bar.pop());
    const pd = pontos(j.d); let linha, v;
    if (pj > 21) { linha = 'bjEstourou'; v = j.b; }
    else if (natural && !(j.d.length === 2 && pd === 21)) { v = Math.floor(j.b * 1.5); e.saldo += j.b + v; linha = 'bjBlack'; }
    else if (pd > 21 || pj > pd) { v = j.b; e.saldo += 2 * j.b; linha = 'bjGanhou'; }
    else if (pj === pd) { v = 0; e.saldo += j.b; linha = 'bjEmpate'; }
    else { v = j.b; linha = 'bjPerdeu'; }
    delete db.g(c.escopo).bj[c.quemId]; db.salvar();
    return bjMesa(c, j, true, T(linha, { v, s: e.saldo }));
  }

  const dataStr = (n) => `${n.getFullYear()}-${String(n.getMonth() + 1).padStart(2, '0')}-${String(n.getDate()).padStart(2, '0')}`;
  function eco(c) { const u = (db.g(c.escopo).eco[c.quemId] ||= { saldo: 100, ultima: '', seq: 0 }); u.nome = c.nomeUsuario; return u; }
  function avaliar(seg, pal) {
    const r = Array(5).fill('⬛'), resto = {};
    for (let i = 0; i < 5; i++) if (pal[i] === seg[i]) r[i] = '🟩'; else resto[seg[i]] = (resto[seg[i]] || 0) + 1;
    for (let i = 0; i < 5; i++) if (r[i] !== '🟩' && resto[pal[i]] > 0) { r[i] = '🟨'; resto[pal[i]]--; }
    return r.join('');
  }
  async function pessoas(c) {
    const m = await meta(c.jid), eu = [idDe(sock().user?.id), idDe(sock().user?.lid)];
    const l = m.participants.map((p) => p.id).filter((id) => !eu.includes(idDe(id)));
    return l.length ? l : m.participants.map((p) => p.id);
  }

  // Chamado a cada 15 s: lembretes pedidos.
  async function tique() {
    const agora = Date.now(), c = cfg(), on = (k) => c.comandos.find((x) => x.k === k)?.on;
    if (on('velha')) await gr.tique().catch((e) => log('velha: ' + e.message));
    if (on('lembretes')) {
      const vencidos = db.d.lemb.filter((x) => x.quando <= agora);
      if (vencidos.length) { db.d.lemb = db.d.lemb.filter((x) => x.quando > agora); db.salvar(); }
      for (const l of vencidos) { try { await enviar(l.jid, { text: I.T(cfg().idioma || 'pt', 'lembAviso', { quem: arroba(l.quem), texto: l.texto }), mentions: [l.quem] }); } catch (e) { log('lembrete falhou: ' + e.message); } }
    }
  }

  // Reação na mensagem de quem pediu: ⏳ assim que o bot começa, ✅ quando deu certo, ❌ quando não deu. Só nos comandos que demoram.
  for (const k of ['s', 'fs', 'cs', 'sa', 'fsa', 'csa', 'midia', 'dl', 't', 'roleta']) {
    const f = H[k];
    H[k] = async (c) => {
      const inicio = reagir(c, '⏳'); let ok = false;
      try { ok = await f(c); return ok; } finally { await inicio; reagir(c, ok ? '✅' : '❌'); }
    };
  }

  const mod = require('./moderacao.js')({ db, cfg, sock, log, enviar, meta, ehAdmin, idDe, arroba, resp, fim, T, U, norm, alvo, souEu, esquecer });
  const gr = require('./grupo.js')({ db, sock, enviar, meta, alvo, canon, souEu, idDe, arroba, resp, fim, T, U, N });
  Object.assign(H, mod.H, gr.H);
  return { H, meta, ehAdmin, enviar, tique, idDe, arroba, hoje: () => hoje(), norm, moderar: mod.moderar, contar: gr.contar, aoMudarParticipantes: mod.aoMudarParticipantes };
};
