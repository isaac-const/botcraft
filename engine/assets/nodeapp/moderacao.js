// Moderação de grupo: boas-vindas, despedida, anti-link, palavras bloqueadas, !todos, banir, promover, rebaixar, advertir, perdoar e regras.
// Configuração por grupo em db.d.mod[jid] = { bv: { on, t }, dp: { on, t }, al: bool, pal: [palavras] }.
// Só vale em grupo onde o dono ligou o bot; cada recurso também respeita o interruptor do comando no app.
const I = require('./i18n.js');

const LINK = /(?:https?:\/\/|www\.)\S+|chat\.whatsapp\.com\/\S+|\b[a-z0-9-]{2,}\.(?:com|net|org|br|me|io|gg|ly|co|app|xyz|info|tv|link|site|online|store|shop|dev|ai)\b(?:\/\S*)?/i;
const esc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

module.exports = ({ db, cfg, sock, log, enviar, meta, ehAdmin, idDe, arroba, resp, fim, T, U, norm, alvo, souEu, esquecer }) => {
  const M = (jid) => ((db.d.mod ??= {})[jid] ??= { bv: { on: false, t: '' }, dp: { on: false, t: '' }, al: false, pal: [], adv: {}, regras: '' });
  const ligado = (k) => !!cfg().comandos.find((x) => x.k === k)?.on;
  const euIds = () => [sock().user?.id, sock().user?.lid].filter(Boolean).map((x) => x.replace(/:\d+@/, '@'));
  const euAdmin = (m) => euIds().some((id) => ehAdmin(m, id));
  const avisouSemAdmin = new Map(), ADV_MAX = 3;

  async function avisarSemAdmin(jid) {
    if (Date.now() - (avisouSemAdmin.get(jid) || 0) < 6 * 3600e3) return;
    avisouSemAdmin.set(jid, Date.now());
    await enviar(jid, { text: T('semAdmin') });
  }

  // Liga, desliga ou define o texto. Sem argumento alterna; "on"/"off" (ou ativar/desativar em qualquer idioma) força.
  const OFF = () => ['off', '0', 'no', ...I.apelidos('desativar')], ON = () => ['on', '1', 'yes', ...I.apelidos('ativar')];
  function parse(args) { const a = norm(args.trim()); if (!a) return 'alterna'; if (OFF().includes(a)) return 'off'; if (ON().includes(a)) return 'on'; return 'texto'; }

  async function boasOuDespedida(c, k) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const m = M(c.jid), r = m[k], nome = T(k === 'bv' ? 'nBv' : 'nDp'), modo = parse(c.args);
    if (modo === 'texto') { r.t = c.args.trim().slice(0, 500); r.on = true; db.salvar(); return fim(true, c, T('modSalvo', { x: nome })); }
    r.on = modo === 'alterna' ? !r.on : modo === 'on'; db.salvar();
    return fim(true, c, T(r.on ? 'modOn' : 'modOff', { x: nome }));
  }

  // Banir, promover e rebaixar: o alvo é a pessoa marcada ou a dona da mensagem respondida.
  async function mudar(c, acao) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const p = await alvo(c);
    if (!p) return fim(false, c, T('alvoUso', { c: U(c) }));
    if (souEu(p)) return fim(false, c, T('alvoEu'));
    const adm = !!p.admin;
    if (acao === 'remove' && adm) return fim(false, c, T('alvoAdmin'));
    if (acao === 'promote' && adm) return fim(false, c, T('jaAdmin', { x: arroba(p.id) }), [p.id]);
    if (acao === 'demote' && !adm) return fim(false, c, T('naoAdmin', { x: arroba(p.id) }), [p.id]);
    if (!euAdmin(await meta(c.jid))) return fim(false, c, T('admFalhou'));
    if (!(await grupoMuda(c.jid, p.id, acao))) return fim(false, c, T('admFalhou'));
    return fim(true, c, T(acao === 'remove' ? 'banido' : acao === 'promote' ? 'promovido' : 'rebaixado', { x: arroba(p.id) }), [p.id]);
  }
  async function grupoMuda(jid, quem, acao) {
    try {
      const r = await sock().groupParticipantsUpdate(jid, [quem], acao); esquecer(jid);
      return !r?.[0]?.status || String(r[0].status) === '200';
    } catch (e) { log('grupo: ' + acao + ' falhou: ' + e.message); return false; }
  }
  const semArroba = (s) => s.replace(/@\S+/g, '').trim().slice(0, 120);

  async function advertir(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const p = await alvo(c);
    if (!p) return fim(false, c, T('alvoUso', { c: U(c) }));
    if (souEu(p)) return fim(false, c, T('alvoEu'));
    if (p.admin) return fim(false, c, T('alvoAdmin'));
    const adv = (M(c.jid).adv ??= {}), id = idDe(p.id), n = (adv[id] = (adv[id] || 0) + 1), motivo = semArroba(c.args);
    db.salvar();
    if (n >= ADV_MAX) {
      if (euAdmin(await meta(c.jid)) && (await grupoMuda(c.jid, p.id, 'remove'))) { delete adv[id]; db.salvar(); return fim(true, c, T('advBan', { x: arroba(p.id), m: ADV_MAX }), [p.id]); }
      return fim(true, c, T('advBanSem', { x: arroba(p.id), m: ADV_MAX }), [p.id]);
    }
    return fim(true, c, T('advertido', { x: arroba(p.id), n, m: ADV_MAX }) + (motivo ? '\n' + T('motivo', { r: motivo }) : ''), [p.id]);
  }
  async function perdoar(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const p = await alvo(c);
    if (!p) return fim(false, c, T('alvoUso', { c: U(c) }));
    const adv = (M(c.jid).adv ??= {}), id = idDe(p.id);
    if (!adv[id]) return fim(false, c, T('perdoadoNao', { x: arroba(p.id) }), [p.id]);
    if (--adv[id] <= 0) delete adv[id]; db.salvar();
    return fim(true, c, T('perdoado', { x: arroba(p.id), n: adv[id] || 0, m: ADV_MAX }), [p.id]);
  }
  async function regras(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const m = M(c.jid), novo = c.args.trim();
    if (novo) {
      if (!c.admin) return fim(false, c, T('regrasAdmin'));
      m.regras = novo.slice(0, 1500); db.salvar(); return fim(true, c, T('regrasSalvas'));
    }
    if (!m.regras) return fim(true, c, T('regrasVazio', { c: U(c) }));
    return fim(true, c, T('regrasTitulo', { g: (await meta(c.jid)).subject || '', t: m.regras }));
  }

  const H = {
    banir: (c) => mudar(c, 'remove'), promover: (c) => mudar(c, 'promote'), rebaixar: (c) => mudar(c, 'demote'), advertir, perdoar, regras,
    boasvindas: (c) => boasOuDespedida(c, 'bv'),
    despedida: (c) => boasOuDespedida(c, 'dp'),
    async antilink(c) {
      if (!c.grupo) return fim(false, c, T('modSoGrupo'));
      const m = M(c.jid), modo = parse(c.args);
      m.al = modo === 'alterna' ? !m.al : modo !== 'off'; db.salvar();
      await resp(c, T(m.al ? 'modOn' : 'modOff', { x: T('nAl') }));
      if (m.al && !euAdmin(await meta(c.jid))) await resp(c, T('semAdmin'));
      return true;
    },
    async bloquear(c) {
      if (!c.grupo) return fim(false, c, T('modSoGrupo'));
      const m = M(c.jid), p = norm(c.args.trim()).replace(/\s+/g, ' ').slice(0, 40);
      if (!p) return fim(true, c, m.pal.length ? T('palLista', { l: m.pal.join(', ') }) : T('palVazia', { c: U(c) }));
      if (!m.pal.includes(p)) { m.pal.push(p); if (m.pal.length > 200) m.pal.shift(); db.salvar(); }
      await resp(c, T('palAdd', { p }));
      if (!euAdmin(await meta(c.jid))) await resp(c, T('semAdmin'));
      return true;
    },
    async desbloquear(c) {
      if (!c.grupo) return fim(false, c, T('modSoGrupo'));
      const m = M(c.jid), p = norm(c.args.trim()).replace(/\s+/g, ' ');
      const i = m.pal.indexOf(p);
      if (!p || i < 0) return fim(false, c, T('palNao'));
      m.pal.splice(i, 1); db.salvar(); return fim(true, c, T('palDel', { p }));
    },
    async todos(c) {
      if (!c.grupo) return fim(false, c, T('modSoGrupo'));
      const ids = (await meta(c.jid)).participants.map((p) => p.id);
      await resp(c, `${c.args.trim() || T('todosPadrao')}\n\n${ids.map(arroba).join(' ')}`, ids); return true;
    },
  };

  /** Apaga a mensagem se tiver link (anti-link) ou palavra bloqueada. Devolve true se apagou. */
  async function moderar(msg, jid, texto, comando = false) {
    const m = db.d.mod?.[jid]; if (!m || !texto) return false;
    let aviso = null;
    if (m.al && !comando && ligado('antilink') && LINK.test(texto)) aviso = 'alAviso';
    else if (m.pal.length && ligado('bloquear')) { const n = ' ' + norm(texto).replace(/[^a-z0-9]+/g, ' ') + ' '; if (m.pal.some((p) => n.includes(' ' + p.replace(/[^a-z0-9]+/g, ' ').trim() + ' '))) aviso = 'palAviso'; }
    if (!aviso) return false;
    const quem = msg.key.participant; if (!quem) return false;
    const g = await meta(jid);
    if (ehAdmin(g, quem)) return false;
    if (!euAdmin(g)) { await avisarSemAdmin(jid); return false; }
    await sock().sendMessage(jid, { delete: msg.key });
    await enviar(jid, { text: T(aviso, { nome: arroba(quem) }), mentions: [quem] });
    log('moderação: mensagem apagada (' + aviso + ')');
    return true;
  }

  /** Evento group-participants.update: manda boas-vindas ou despedida. */
  async function aoMudarParticipantes({ id, participants, action }) {
    esquecer(id); // a lista de admins e membros mudou: força ler de novo
    try {
      if (!db.d.ativos?.[id]) return;
      const m = db.d.mod?.[id]; if (!m) return;
      const k = action === 'add' ? 'bv' : action === 'remove' ? 'dp' : null;
      if (!k || !m[k].on || !ligado(k === 'bv' ? 'boasvindas' : 'despedida')) return;
      const g = await sock().groupMetadata(id), eu = euIds().map(idDe);
      for (const p of participants || []) {
        const jid = typeof p === 'string' ? p : p.id; if (!jid || eu.includes(idDe(jid))) continue;
        const modelo = m[k].t || T(k === 'bv' ? 'bvPadrao' : 'dpPadrao', { nome: '@nome', grupo: '@grupo' });
        const texto = modelo.replace(/@nome|\{nome\}/gi, arroba(jid)).replace(/@grupo|\{grupo\}/gi, g.subject || '');
        await enviar(id, { text: texto, mentions: [jid] });
      }
    } catch (e) { log('boas-vindas falhou: ' + e.message); }
  }

  return { H, moderar, aoMudarParticipantes };
};
