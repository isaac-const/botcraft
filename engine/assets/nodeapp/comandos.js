// Comandos do BotCraft. Cada função recebe o contexto da mensagem e responde pelo socket.
const fs = require('fs'), path = require('path');
const PALAVRAS = require('./palavras.js');

const norm = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
const pick = (a) => a[Math.floor(Math.random() * a.length)];
const idDe = (j) => (j || '').split(':')[0].split('@')[0];
const arroba = (j) => '@' + idDe(j);
const hoje = () => { const n = new Date(); return `${n.getFullYear()}-${String(n.getMonth() + 1).padStart(2, '0')}-${String(n.getDate()).padStart(2, '0')}`; };
const nivelDe = (xp) => Math.floor(Math.sqrt(xp / 50));
const barra = (p, n = 10) => '█'.repeat(Math.round(p * n)) + '░'.repeat(n - Math.round(p * n));

const PADRAO_BOAS = 'Bem-vindo(a) ao grupo, {nome}! 👋';
const BOLA = ['Sim, com certeza.', 'Tudo indica que sim.', 'Pode apostar.', 'Sem dúvida.', 'Talvez.', 'Pergunte de novo mais tarde.', 'Melhor não contar agora.', 'Não conte com isso.', 'Minha resposta é não.', 'Duvido muito.', 'As chances são boas.', 'Os sinais dizem que não.'];
const MICOS = ['mande um áudio cantando um trecho de música', 'conte seu maior mico', 'troque a foto do perfil por uma escolhida pelo grupo por 1 hora', 'mande um elogio sincero para a última pessoa que falou', 'diga uma verdade que ninguém sabe', 'faça 10 flexões e prove', 'fale só em rima nas próximas 5 mensagens', 'conte qual foi a última coisa que pesquisou no celular', 'mande a última foto da galeria', 'imite um animal em áudio'];
const SHIP = [[0, 'Melhor ficarem só na amizade.'], [30, 'Dá pra tentar com muito esforço.'], [50, 'Tem potencial!'], [70, 'Combinam bastante.'], [90, 'Casal perfeito!']];

module.exports = (env) => {
  const { B, pino, db, cfg, sock, work, sleep, log, enviado } = env;
  const logger = pino({ level: 'silent' });
  const metas = new Map(), contagem = new Map(), apostou = new Map();

  async function meta(jid) {
    let m = metas.get(jid);
    if (!m || Date.now() - m.t > 600000) { m = { t: Date.now(), m: await sock().groupMetadata(jid) }; metas.set(jid, m); }
    return m.m;
  }
  const ehAdmin = (m, quem) => !!m.participants.find((x) => (x.id === quem || x.phoneNumber === quem || x.lid === quem) && x.admin);
  async function enviar(jid, conteudo, opc) { const r = await sock().sendMessage(jid, conteudo, opc); if (r?.key?.id) enviado(r.key.id); return r; }
  const fim = async (v, c, texto, mencoes) => { await resp(c, texto, mencoes); return v; };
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
    for (let i = 0; i < 60; i++) {
      await sleep(250);
      if (fs.existsSync(o)) { const w = fs.readFileSync(o); fs.unlinkSync(o); return w; }
    }
    return null;
  }
  async function figurinha(c) {
    const alvo = achar(c, 'imageMessage');
    if (!alvo) return fim(false, c, `Mande uma foto com a legenda ${c.pre}${c.nome}, ou responda uma foto com ${c.pre}${c.nome}.`);
    const w = await converter(await baixar(alvo), c.cmd.k);
    if (!w) { log('conversão demorou demais'); return false; }
    await enviar(c.jid, { sticker: w }, { quoted: c.msg }); return true;
  }

  const H = {
    s: figurinha, fs: figurinha, cs: figurinha,
    async midia(c) {
      const alvo = achar(c, 'stickerMessage');
      if (!alvo) return fim(false, c, `Responda uma figurinha com ${c.pre}${c.nome}.`);
      const p = await converter(await baixar(alvo), 'midia');
      if (!p) return false;
      await enviar(c.jid, { image: p }, { quoted: c.msg }); return true;
    },
    async traduzir(c) {
      let alvo = 'pt', resto = c.args;
      const m = resto.match(/^([a-z]{2}(?:-[a-zA-Z]{2})?)(?:\s+|$)/);
      if (m) { alvo = m[1]; resto = resto.slice(m[0].length); }
      const q = c.msg.message.extendedTextMessage?.contextInfo?.quotedMessage;
      const texto = (resto || q?.conversation || q?.extendedTextMessage?.text || q?.imageMessage?.caption || '').trim();
      if (!texto) return fim(false, c, `Responda uma mensagem com ${c.pre}${c.nome} (ou ${c.pre}${c.nome} en para inglês), ou escreva o texto depois do comando.`);
      const g = async () => { const j = await (await fetch('https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=' + encodeURIComponent(alvo) + '&q=' + encodeURIComponent(texto), { signal: AbortSignal.timeout(10000) })).json(); return [j[0].map((x) => x[0]).join(''), j[2]]; };
      const mm = async () => { const j = await (await fetch('https://api.mymemory.translated.net/get?langpair=Autodetect|' + encodeURIComponent(alvo) + '&q=' + encodeURIComponent(texto.slice(0, 450)), { signal: AbortSignal.timeout(10000) })).json(); if (j.responseStatus !== 200) throw new Error('mm'); return [j.responseData.translatedText, j.responseData.detectedLanguage]; };
      for (const f of [g, mm]) {
        try { const [t, de] = await f(); await resp(c, `🌐 ${de || '?'} → ${alvo}\n${t}`); return true; } catch (e) { log('tradução: ' + e.message); }
      }
      await resp(c, 'Não consegui traduzir agora. Confira a internet e tente de novo.'); return false;
    },
    async menu(c) { await resp(c, cfg().menu || 'O menu ainda não foi configurado no app.'); return true; },
    async antilink(c) { await resp(c, 'Antilink ligado: apago links de quem não é admin. Para isso eu preciso ser admin do grupo.'); return true; },

    async aniversarios(c) {
      const g = db.g(c.jid), a = c.args.trim();
      const ap = a.match(/^apagar\s+(.+)/i);
      if (ap) {
        if (!c.admin) return fim(false, c, 'Só admins apagam aniversários.');
        const antes = g.nivers.length; g.nivers = g.nivers.filter((n) => norm(n.nome) !== norm(ap[1].trim())); db.salvar();
        await resp(c, g.nivers.length < antes ? 'Apagado.' : 'Não achei esse nome.'); return true;
      }
      const m = a.match(/^(\d{1,2})\/(\d{1,2})\s+(.+)/);
      if (m) {
        const d = +m[1], mes = +m[2];
        if (d < 1 || d > 31 || mes < 1 || mes > 12) return fim(false, c, 'Data inválida. Use dia/mês, por exemplo: ' + c.pre + c.nome + ' 25/12 Ana');
        g.nivers = g.nivers.filter((n) => norm(n.nome) !== norm(m[3].trim())); g.nivers.push({ d, m: mes, nome: m[3].trim() }); db.salvar();
        await resp(c, `🎂 Guardei: ${m[3].trim()} faz aniversário em ${String(d).padStart(2, '0')}/${String(mes).padStart(2, '0')}.`); return true;
      }
      if (!g.nivers.length) return fim(true, c, `Nenhum aniversário guardado. Use ${c.pre}${c.nome} 25/12 Ana.`);
      const n = new Date(), ref = new Date(n.getFullYear(), n.getMonth(), n.getDate());
      const prox = g.nivers.map((x) => { let d = new Date(n.getFullYear(), x.m - 1, x.d); if (d < ref) d = new Date(n.getFullYear() + 1, x.m - 1, x.d); return { ...x, falta: Math.round((d - ref) / 864e5) }; }).sort((x, y) => x.falta - y.falta).slice(0, 6);
      await resp(c, '🎂 *Próximos aniversários*\n' + prox.map((x) => `${String(x.d).padStart(2, '0')}/${String(x.m).padStart(2, '0')} · ${x.nome}${x.falta === 0 ? ' (hoje!)' : x.falta === 1 ? ' (amanhã)' : ` (em ${x.falta} dias)`}`).join('\n')); return true;
    },
    async lembretes(c) {
      const m = c.args.match(/^(?:(\d+)\s*(s|m|min|h|d)|(\d{1,2}):(\d{2}))\s+(.+)/is);
      if (!m) return fim(false, c, `Como usar: ${c.pre}${c.nome} 30m beber água  ou  ${c.pre}${c.nome} 18:30 reunião`);
      let quando;
      if (m[1]) quando = Date.now() + +m[1] * { s: 1e3, m: 6e4, min: 6e4, h: 36e5, d: 864e5 }[m[2]];
      else { const d = new Date(); d.setHours(+m[3], +m[4], 0, 0); if (d.getTime() <= Date.now()) d.setDate(d.getDate() + 1); quando = d.getTime(); }
      if (quando - Date.now() < 5000) return fim(false, c, 'Use pelo menos 5 segundos.');
      db.d.lemb.push({ jid: c.jid, quando, texto: m[5].trim(), quem: c.quem }); db.salvar();
      const h = new Date(quando);
      await resp(c, `⏰ Combinado! Aviso às ${String(h.getHours()).padStart(2, '0')}:${String(h.getMinutes()).padStart(2, '0')}${h.toDateString() !== new Date().toDateString() ? ' do dia ' + h.getDate() + '/' + (h.getMonth() + 1) : ''}. O bot precisa estar ligado nessa hora.`); return true;
    },

    async boasvindas(c) {
      const g = db.g(c.jid), a = c.args.trim();
      if (a === 'padrao') { delete g.boas; db.salvar(); await resp(c, 'Voltei ao texto padrão de boas-vindas.'); return true; }
      if (a) { g.boas = a.slice(0, 500); db.salvar(); await resp(c, '👋 Texto de boas-vindas salvo. Use {nome} para marcar quem entrar.'); return true; }
      await resp(c, '👋 Texto atual:\n' + (g.boas || PADRAO_BOAS) + `\n\nPara mudar: ${c.pre}${c.nome} seu texto com {nome}. Para voltar: ${c.pre}${c.nome} padrao`); return true;
    },
    async sorteio(c) {
      const a = c.args.trim();
      if (a) { const l = a.split(/\s*,\s*|\s+ou\s+/i).filter(Boolean); await resp(c, `🎲 Sorteado: *${pick(l.length > 1 ? l : a.split(/\s+/))}*`); return true; }
      if (!c.grupo) return fim(false, c, `Escreva as opções: ${c.pre}${c.nome} pizza, sushi`);
      const p = await pessoas(c); const x = pick(p);
      await resp(c, `🎲 O sorteado foi ${arroba(x)}!`, [x]); return true;
    },
    async ship(c) {
      let alvo = c.mencionados.slice(0, 2);
      if (alvo.length === 1) alvo = [c.quem, alvo[0]];
      if (!alvo.length) { if (!c.grupo) return fim(false, c, `Marque duas pessoas: ${c.pre}${c.nome} @ana @leo`); const p = await pessoas(c); const a = pick(p); alvo = [a, pick(p.filter((x) => x !== a).length ? p.filter((x) => x !== a) : p)]; }
      const chave = alvo.map(idDe).sort().join('+'); let h = 0; for (const ch of chave) h = (h * 31 + ch.charCodeAt(0)) % 101;
      const msg = [...SHIP].reverse().find(([min]) => h >= min)[1];
      await resp(c, `💘 ${arroba(alvo[0])} + ${arroba(alvo[1])}\n${barra(h / 100)} ${h}%\n${msg}`, alvo); return true;
    },
    async roleta(c) {
      if (!c.grupo) return fim(false, c, 'A roleta só funciona em grupo.');
      const p = await pessoas(c), x = pick(p);
      await resp(c, `🎡 A roleta parou em ${arroba(x)}!\nDesafio: ${pick(MICOS)}.`, [x]); return true;
    },
    async dado(c) { const n = Math.min(1000, Math.max(2, parseInt(c.args) || 6)); await resp(c, `🎲 d${n}: *${1 + Math.floor(Math.random() * n)}*`); return true; },
    async moeda(c) { await resp(c, '🪙 ' + pick(['Cara!', 'Coroa!'])); return true; },
    async escolher(c) {
      const l = c.args.split(/\s*,\s*|\s+ou\s+/i).filter(Boolean);
      if (l.length < 2) return fim(false, c, `Dê pelo menos duas opções: ${c.pre}${c.nome} pizza ou sushi`);
      await resp(c, `🤔 Eu escolho: *${pick(l)}*`); return true;
    },
    async bola(c) { if (!c.args.trim()) return fim(false, c, `Faça uma pergunta: ${c.pre}${c.nome} vai dar certo?`); await resp(c, '🎱 ' + pick(BOLA)); return true; },

    async xp(c) {
      const g = db.g(c.escopo), u = g.xp[c.quemId] || { xp: 0 }, n = nivelDe(u.xp), base = 50 * n * n, prox = 50 * (n + 1) * (n + 1);
      const pos = Object.values(g.xp).filter((x) => x.xp > u.xp).length + 1;
      await resp(c, `⭐ ${arroba(c.quem)}\nNível *${n}* · ${u.xp} XP\n${barra((u.xp - base) / (prox - base))} ${u.xp - base}/${prox - base}\nPosição: ${pos}º`, [c.quem]); return true;
    },
    async rankxp(c) {
      const l = Object.entries(db.g(c.escopo).xp).sort((a, b) => b[1].xp - a[1].xp).slice(0, 10);
      if (!l.length) return fim(true, c, 'Ninguém tem XP ainda. Converse no grupo!');
      await resp(c, '🏆 *Ranking de XP*\n' + l.map(([id, u], i) => `${i + 1}. ${u.nome || '@' + id} · nível ${nivelDe(u.xp)} · ${u.xp} XP`).join('\n')); return true;
    },
    async saldo(c) { const e = eco(c); await resp(c, `🪙 ${arroba(c.quem)}: *${e.saldo}* moedas${e.seq > 1 ? ` · sequência de ${e.seq} dias` : ''}`, [c.quem]); return true; },
    async diaria(c) {
      const e = eco(c), h = hoje();
      if (e.ultima === h) return fim(true, c, 'Você já pegou a diária de hoje. Volte amanhã!');
      const ontem = new Date(); ontem.setDate(ontem.getDate() - 1);
      e.seq = e.ultima === dataStr(ontem) ? e.seq + 1 : 1; e.ultima = h;
      const v = 100 + 10 * Math.min(e.seq - 1, 10); e.saldo += v; db.salvar();
      await resp(c, `🎁 +${v} moedas! Saldo: ${e.saldo}${e.seq > 1 ? ` · sequência de ${e.seq} dias` : ''}`); return true;
    },
    async ranking(c) {
      const l = Object.entries(db.g(c.escopo).eco).sort((a, b) => b[1].saldo - a[1].saldo).slice(0, 10);
      if (!l.length) return fim(true, c, `Ninguém tem moedas ainda. Use ${c.pre}diaria!`);
      await resp(c, '🪙 *Ranking de moedas*\n' + l.map(([id, u], i) => `${i + 1}. ${u.nome || '@' + id} · ${u.saldo}`).join('\n')); return true;
    },
    async apostas(c) {
      const e = eco(c), a = c.args.trim().toLowerCase();
      const v = a === 'tudo' ? e.saldo : parseInt(a);
      if (!(v > 0)) return fim(false, c, `Quanto? ${c.pre}${c.nome} 50  ou  ${c.pre}${c.nome} tudo`);
      if (v > e.saldo) return fim(false, c, `Você só tem ${e.saldo} moedas. Pegue mais com ${c.pre}diaria.`);
      const k = c.escopo + c.quemId, ult = apostou.get(k) || 0;
      if (Date.now() - ult < 8000) return fim(false, c, 'Calma, espere uns segundos entre apostas.');
      apostou.set(k, Date.now());
      const ganhou = Math.random() < 0.45; e.saldo += ganhou ? v : -v; db.salvar();
      await resp(c, ganhou ? `🎉 Ganhou! +${v} moedas. Saldo: ${e.saldo}` : `💸 Perdeu ${v} moedas. Saldo: ${e.saldo}`); return true;
    },
    async termo(c) {
      const t = db.d.termo, h = hoje();
      if (t.dia !== h) { t.dia = h; t.jog = {}; }
      const dias = Math.floor(new Date().setHours(12, 0, 0, 0) / 864e5), segredo = PALAVRAS[(dias * 37 + 11) % PALAVRAS.length];
      const j = (t.jog[c.quemId] ||= { t: [], fim: false });
      const tela = () => j.t.map((p) => `${avaliar(segredo, p)} ${p.toUpperCase()}`).join('\n');
      const palpite = norm(c.args.trim());
      if (!palpite) {
        await resp(c, `🟩 *Termo do dia*\nAdivinhe a palavra de 5 letras em 6 tentativas.\n🟩 letra certa · 🟨 no lugar errado · ⬛ não tem\nEnvie ${c.pre}${c.nome} palavra\n` + (j.t.length ? '\n' + tela() + (j.fim ? '' : `\nTentativas: ${j.t.length}/6`) : '')); return true;
      }
      if (j.fim) return fim(true, c, 'Você já terminou o termo de hoje. Volte amanhã!\n\n' + tela());
      if (!/^[a-z]{5}$/.test(palpite)) return fim(false, c, 'A palavra precisa ter 5 letras.');
      j.t.push(palpite);
      let extra = '';
      if (palpite === segredo) { j.fim = true; const e = eco(c); e.saldo += 50; extra = `\n🎉 Acertou em ${j.t.length}/6! +50 moedas.`; }
      else if (j.t.length >= 6) { j.fim = true; extra = `\n😢 Acabaram as tentativas. A palavra era *${segredo.toUpperCase()}*.`; }
      else extra = `\nTentativas: ${j.t.length}/6`;
      db.salvar(); await resp(c, tela() + extra); return true;
    },
  };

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

  // Ganho de XP a cada mensagem (1 vez por minuto por pessoa). Devolve a mensagem de subida de nível, se houver.
  function ganharXp(escopo, quemId, nome) {
    const u = (db.g(escopo).xp[quemId] ||= { xp: 0, ult: 0 }); u.nome = nome || u.nome;
    if (Date.now() - u.ult < 60000) return null;
    const antes = nivelDe(u.xp); u.xp += 15 + Math.floor(Math.random() * 11); u.ult = Date.now(); db.salvar();
    return nivelDe(u.xp) > antes ? nivelDe(u.xp) : null;
  }

  // Chamado a cada 15 s: lembretes e aniversários do dia.
  async function tique() {
    const agora = Date.now(), c = cfg(), on = (k) => c.comandos.find((x) => x.k === k)?.on;
    if (on('lembretes')) {
      const vencidos = db.d.lemb.filter((x) => x.quando <= agora);
      if (vencidos.length) { db.d.lemb = db.d.lemb.filter((x) => x.quando > agora); db.salvar(); }
      for (const l of vencidos) { try { await enviar(l.jid, { text: `⏰ ${arroba(l.quem)} lembrete: ${l.texto}`, mentions: [l.quem] }); } catch (e) { log('lembrete falhou: ' + e.message); } }
    }
    const n = new Date();
    if (on('aniversarios') && n.getHours() >= 8) {
      for (const [jid, g] of Object.entries(db.d.g)) {
        if (g.avisou === hoje() || !g.nivers?.length) continue;
        g.avisou = hoje(); db.salvar();
        const l = g.nivers.filter((x) => x.d === n.getDate() && x.m === n.getMonth() + 1);
        if (l.length) { try { await enviar(jid, { text: '🎂🎉 Hoje é aniversário de ' + l.map((x) => `*${x.nome}*`).join(' e ') + '! Parabéns!' }); } catch (e) { log('niver falhou: ' + e.message); } }
      }
    }
  }

  async function entrou(jid, quem) {
    const g = db.g(jid), t = (g.boas || PADRAO_BOAS);
    await enviar(jid, { text: t.replace(/\{nome\}/gi, arroba(quem)), mentions: [quem] });
  }

  return { entrou, H, meta, ehAdmin, enviar, ganharXp, tique, idDe, arroba, hoje: () => hoje(), norm };
};
