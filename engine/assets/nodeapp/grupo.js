// Vida do grupo: atividade (!topativos, !fantasmas), jogo da velha e moedas entre pessoas (!transferir, !roubar).
// Dados por grupo em db.g(jid): at[id] = { n mensagens, xp, u última mensagem, x último xp, nome }, desde (início da contagem), vh (jogo da velha).
const I = require('./i18n.js');

const DIA = 864e5;
const LINHAS = [[0, 1, 2], [3, 4, 5], [6, 7, 8], [0, 3, 6], [1, 4, 7], [2, 5, 8], [0, 4, 8], [2, 4, 6]];
const NUM = ['1️⃣', '2️⃣', '3️⃣', '4️⃣', '5️⃣', '6️⃣', '7️⃣', '8️⃣', '9️⃣'];
const nivelDe = (xp) => Math.floor(Math.sqrt(xp / 50));
const IGNORA = new Set(['protocolMessage', 'reactionMessage', 'editedMessage', 'senderKeyDistributionMessage', 'messageContextInfo']);
const ESPERA_ROUBO = 30 * 60e3, PROTEGIDO = 10 * 60e3;

module.exports = ({ db, sock, enviar, meta, alvo, canon, souEu, idDe, arroba, resp, fim, T, U, N }) => {
  const conta = (jid, id) => (db.g(jid).eco[id] ||= { saldo: 100, ultima: '', seq: 0 });
  const semArroba = (s) => s.replace(/@\S+/g, '').trim();

  /** Conta uma mensagem de grupo (só em grupo ligado): alimenta !topativos e !fantasmas. */
  function contar(jid, quem, nome, conteudo) {
    if (!quem || !conteudo || !Object.keys(conteudo).some((k) => !IGNORA.has(k))) return;
    const g = db.g(jid), id = idDe(quem), t = Date.now();
    g.desde ??= t;
    const a = ((g.at ??= {})[id] ??= { n: 0, xp: 0, u: 0, x: 0 });
    a.n++; a.u = t; if (nome) a.nome = nome.slice(0, 30);
    if (t - a.x >= 30000) { a.xp += 5; a.x = t; } // um ponto de experiência a cada 30 s de conversa, para spam não render nível
    db.salvar();
  }

  async function topativos(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const l = Object.entries(db.g(c.jid).at || {}).sort((a, b) => b[1].n - a[1].n);
    if (!l.length) return fim(true, c, T('topVazio'));
    const medalha = (i) => ['🥇', '🥈', '🥉'][i] || (i + 1) + '.';
    const linhas = l.slice(0, 10).map(([id, a], i) => medalha(i) + ' ' + T('topLinha', { x: a.nome || '+' + id, n: a.n, l: nivelDe(a.xp) }));
    const eu = l.findIndex(([id]) => id === c.quemId);
    const extra = eu >= 10 ? '\n\n' + T('topVoce', { i: eu + 1, n: l[eu][1].n, l: nivelDe(l[eu][1].xp) }) : '';
    await resp(c, T('topTitulo') + '\n' + linhas.join('\n') + extra); return true;
  }

  async function fantasmas(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const dias = Math.min(365, Math.max(1, parseInt(c.args) || 7)), g = db.g(c.jid), corte = Date.now() - dias * DIA;
    const at = g.at || {}, nomes = db.d.nomes || {}, m = await meta(c.jid), lista = [];
    for (const p of m.participants) {
      if (souEu(p)) continue;
      const ids = [p.id, p.lid, p.phoneNumber].filter(Boolean), u = Math.max(0, ...ids.map((x) => at[idDe(x)]?.u || 0));
      // Quem nunca apareceu só conta como fantasma se o bot já observa o grupo há mais dias que o pedido.
      if (!(u ? u < corte : g.desde && g.desde <= corte)) continue;
      const a = ids.map((x) => at[idDe(x)]).find(Boolean);
      lista.push(a?.nome || ids.map((x) => nomes[x]).find(Boolean) || '+' + idDe(p.phoneNumber || p.id));
    }
    const desde = g.desde && g.desde > corte ? '\n\n' + T('fantasmasDesde', { d: Math.floor((Date.now() - g.desde) / DIA) }) : !g.desde ? '\n\n' + T('fantasmasDesde', { d: 0 }) : '';
    if (!lista.length) return fim(true, c, T('fantasmasNenhum', { d: dias }) + desde);
    const topo = lista.slice(0, 40).map((x) => '• ' + x).join('\n'), mais = lista.length > 40 ? '\n' + T('fantasmasMais', { n: lista.length - 40 }) : '';
    return fim(true, c, T('fantasmas', { d: dias, n: lista.length }) + '\n' + topo + mais + desde);
  }

  // ---- jogo da velha ----
  const casa = (v, i) => (v.b[i] === 'x' ? '❌' : v.b[i] === 'o' ? '⭕' : NUM[i]);
  const tabuleiro = (v) => [0, 3, 6].map((r) => [0, 1, 2].map((k) => casa(v, r + k)).join('')).join('\n');
  const simbolo = (s) => (s === 'x' ? '❌' : '⭕');
  /** Devolve as moedas e apaga o jogo parado. Retorna o jogo expirado (ou null). */
  function expirar(jid) {
    const v = db.g(jid).vh;
    if (!v || Date.now() - v.t < (v.ace ? 10 : 5) * 60e3) return null;
    if (v.bet) { conta(jid, idDe(v.x)).saldo += v.bet; if (v.ace) conta(jid, idDe(v.o)).saldo += v.bet; }
    delete db.g(jid).vh; db.salvar(); return v;
  }
  async function tique() {
    for (const jid of Object.keys(db.d.g)) {
      if (!db.d.g[jid].vh || !db.d.ativos?.[jid]) continue;
      const v = expirar(jid);
      if (v) await enviar(jid, { text: T('velhaExpirou'), mentions: [v.x, v.o] });
    }
  }
  async function velha(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    expirar(c.jid);
    const g = db.g(c.jid), m = await meta(c.jid), eu = canon(m, c.quem), arg = semArroba(c.args), lance = /^[1-9]$/.test(arg) ? +arg : 0;
    let v = g.vh;
    if (lance) {
      if (!v) return fim(false, c, T('velhaSem', { c: U(c) }));
      const sou = eu === v.x ? 'x' : eu === v.o ? 'o' : null;
      if (!sou) return fim(false, c, T('velhaNaoJoga'));
      if (v.vez !== sou) return fim(false, c, T('velhaNaoVez'));
      if (!v.ace) { // a primeira jogada de quem foi desafiado aceita o desafio (e a aposta)
        const cta = conta(c.jid, idDe(v.o));
        if (v.bet && cta.saldo < v.bet) return fim(false, c, T('apostaPouco', { n: cta.saldo, c: N(c, 'diaria') }));
        cta.saldo -= v.bet; v.ace = true;
      }
      if (v.b[lance - 1]) return fim(false, c, T('velhaOcupada'));
      v.b[lance - 1] = sou; v.t = Date.now();
      const ganhou = LINHAS.some((l) => l.every((i) => v.b[i] === sou)), cheio = v.b.every(Boolean);
      if (!ganhou && !cheio) { v.vez = sou === 'x' ? 'o' : 'x'; db.salvar(); return fim(true, c, tabuleiro(v) + '\n' + T('velhaVez', { x: arroba(v[v.vez]), s: simbolo(v.vez) }), [v[v.vez]]); }
      delete g.vh;
      if (ganhou) {
        if (v.bet) conta(c.jid, idDe(v[sou])).saldo += 2 * v.bet; db.salvar();
        return fim(true, c, tabuleiro(v) + '\n' + T('velhaGanhou', { x: arroba(v[sou]) }) + (v.bet ? T('velhaPremio', { v: 2 * v.bet }) : ''), [v[sou]]);
      }
      if (v.bet) { conta(c.jid, idDe(v.x)).saldo += v.bet; conta(c.jid, idDe(v.o)).saldo += v.bet; } db.salvar();
      return fim(true, c, tabuleiro(v) + '\n' + T('velhaEmpate'));
    }
    if (v) return fim(true, c, T('velhaEmCurso') + '\n' + tabuleiro(v) + '\n' + T('velhaVez', { x: arroba(v[v.vez]), s: simbolo(v.vez) }), [v[v.vez]]);
    const p = await alvo(c);
    if (!p) return fim(false, c, T('velhaUso', { c: U(c) }));
    if (souEu(p) || p.id === eu) return fim(false, c, T('alvoEu'));
    const aposta = Math.max(0, parseInt(arg) || 0), eu_ = conta(c.jid, idDe(eu));
    if (aposta > eu_.saldo) return fim(false, c, T('apostaPouco', { n: eu_.saldo, c: N(c, 'diaria') }));
    eu_.saldo -= aposta;
    v = g.vh = { x: eu, o: p.id, bet: aposta, ace: false, b: Array(9).fill(''), vez: 'o', t: Date.now() };
    db.salvar();
    return fim(true, c, T('velhaDesafio', { a: arroba(eu), b: arroba(p.id), c: U(c) }) + (aposta ? T('velhaAposta', { v: aposta }) : '') + '\n' + tabuleiro(v), [eu, p.id]);
  }

  // ---- moedas entre pessoas ----
  async function transferir(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const p = await alvo(c), a = conta(c.jid, c.quemId), arg = semArroba(c.args).toLowerCase();
    const v = I.TUDO().includes(arg) ? a.saldo : parseInt(arg);
    if (!p || !(v > 0)) return fim(false, c, T('transfUso', { c: U(c) }));
    if (souEu(p) || p.id === canon(await meta(c.jid), c.quem)) return fim(false, c, T('alvoEu'));
    if (v > a.saldo) return fim(false, c, T('apostaPouco', { n: a.saldo, c: N(c, 'diaria') }));
    const b = conta(c.jid, idDe(p.id)); a.saldo -= v; b.saldo += v; db.salvar();
    return fim(true, c, T('transfOk', { a: arroba(c.quem), b: arroba(p.id), v, s: a.saldo }), [c.quem, p.id]);
  }
  async function roubar(c) {
    if (!c.grupo) return fim(false, c, T('modSoGrupo'));
    const p = await alvo(c);
    if (!p) return fim(false, c, T('alvoUso', { c: U(c) }));
    if (souEu(p) || p.id === canon(await meta(c.jid), c.quem)) return fim(false, c, T('alvoEu'));
    const ladrao = conta(c.jid, c.quemId), vit = conta(c.jid, idDe(p.id)), agora = Date.now();
    const falta = (ladrao.roubo || 0) + ESPERA_ROUBO - agora;
    if (falta > 0) return fim(false, c, T('roubarCalma', { m: Math.ceil(falta / 60e3) }));
    if (ladrao.saldo < 30) return fim(false, c, T('roubarPouco', { n: 30 }));
    if ((vit.prot || 0) > agora) return fim(false, c, T('roubarProtegido', { x: arroba(p.id) }), [p.id]);
    if (vit.saldo < 50) return fim(false, c, T('roubarPobre', { x: arroba(p.id) }), [p.id]);
    ladrao.roubo = agora;
    let texto;
    if (Math.random() < 0.4) {
      const v = Math.max(1, Math.min(500, Math.floor(vit.saldo * (0.1 + Math.random() * 0.15))));
      vit.saldo -= v; ladrao.saldo += v; vit.prot = agora + PROTEGIDO;
      texto = T('roubarOk', { a: arroba(c.quem), b: arroba(p.id), v, s: ladrao.saldo });
    } else {
      const v = Math.min(ladrao.saldo, Math.max(10, Math.floor(ladrao.saldo * 0.1)));
      ladrao.saldo -= v; vit.saldo += v;
      texto = T('roubarFalhou', { a: arroba(c.quem), b: arroba(p.id), v, s: ladrao.saldo });
    }
    db.salvar(); return fim(true, c, texto, [c.quem, p.id]);
  }

  return { H: { topativos, fantasmas, velha, transferir, roubar }, contar, tique };
};
