/* BotCraft Studio · direção D (evolução da C). Protótipo: nada aqui fala com o WhatsApp.
   Não construído: telas 2 (conta), 6 (grupos), 8 (idioma), 10 (ajuda), 11 (configurações do bot). */
(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const I = {
    home: 'M4 11l8-7 8 7v9a1 1 0 0 1-1 1h-5v-6h-4v6H5a1 1 0 0 1-1-1z', cmds: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
    menu: 'M4 5h16v11H9l-5 4z', plan: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z',
    check: 'M5 12.5l4.5 4.5L19 7.5', warn: 'M12 4l9 16H3zM12 10v4M12 17v.5', x: 'M6 6l12 12M18 6L6 18', plus: 'M12 5v14M5 12h14',
    up: 'M6 14l6-6 6 6', down: 'M6 10l6 6 6-6', search: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4',
    copy: 'M9 9h10v11H9zM5 5h10v2M5 5v11h2', battery: 'M3 8h15v8H3zM18 11h3v2h-3zM6 10v4', pause: 'M8 5v14M16 5v14',
    back: 'M15 5l-7 7 7 7', bolt: 'M13 3L5 13h6l-1 8 8-10h-6z', spin: 'M12 3a9 9 0 1 0 9 9', chev: 'M9 5l7 7-7 7',
    sliders: 'M4 7h10M18 7h2M4 17h2M10 17h10M14 4v6M6 14v6', list: 'M4 6h16M4 12h16M4 18h16', grid: 'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',
    fig: 'M5 4h10l4 4v12H5zM15 4v4h4', midia: 'M4 5h16v14H4zM8 5v14M16 5v14',
    grupo: 'M9 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM3 20c0-3 3-5 6-5s6 2 6 5M17 11a2.5 2.5 0 1 0 0-5M17 15c2.5 0 4 1.5 4 4',
    diver: 'M4 4h16v16H4zM9 9h.01M15 9h.01M9 15h.01M15 15h.01M12 12h.01',
    jogos: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v10M9.5 9.5h4a1.5 1.5 0 0 1 0 3h-3a1.5 1.5 0 0 0 0 3h4',
    alertas: 'M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4', undo: 'M9 7L4 12l5 5M4 12h10a6 6 0 0 1 0 12', gear: 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2', user: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21c0-4 4-6 8-6s8 2 8 6', cloud: 'M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 9a4.5 4.5 0 0 1 0 9z', phone: 'M8 3h8v18H8zM11 18h2', help: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.7.4-1 .9-1 1.7M12 17v.01', bug: 'M9 7a3 3 0 0 1 6 0M7 10h10v5a5 5 0 0 1-10 0zM3 12h4M17 12h4M4 19l3-2M20 19l-3-2M12 10v10', shield: 'M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z', info: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 11v6M12 7.5v.01', trash: 'M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13', logout: 'M10 4H5v16h5M15 8l4 4-4 4M19 12H9', moon: 'M20 14.5A8 8 0 1 1 9.5 4 6.5 6.5 0 0 0 20 14.5z', palette: 'M12 3a9 9 0 1 0 0 18c1.5 0 2-1 1.5-2-.5-1 0-2 1.5-2H17a4 4 0 0 0 4-4c0-5-4-10-9-10zM7.5 11h.01M10 7.5h.01M14.5 7.5h.01', download: 'M12 4v11M7 11l5 5 5-5M5 20h14', upload: 'M12 16V5M7 9l5-5 5 5M5 20h14', sync: 'M20 8a8 8 0 0 0-14-2M4 4v4h4M4 16a8 8 0 0 0 14 2M20 20v-4h-4', mail: 'M4 6h16v12H4zM4 7l8 6 8-6', minus: 'M5 12h14', file: 'M6 3h9l4 4v14H6zM9 12h6M9 16h6', grip: 'M9 6h.01M15 6h.01M9 12h.01M15 12h.01M9 18h.01M15 18h.01',
  };
  const ic = (n, c = '') => `<svg class="ic ${c}" viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="${I[n]}"/></svg>`;
  function forma(n, amp, poly, size = 120) {
    const c = size / 2, r = (c - 2) / (1 + amp), pts = [];
    if (poly) { for (let i = 0; i < n; i++) { const a = (i / n) * 2 * Math.PI - Math.PI / 2; pts.push([c + (c - 3) * Math.cos(a), c + (c - 3) * Math.sin(a)]); } }
    else for (let d = 0; d <= 360; d += 3) { const a = (d * Math.PI) / 180, rr = r * (1 + amp * Math.cos(n * a)); pts.push([c + rr * Math.cos(a), c + rr * Math.sin(a)]); }
    return 'M' + pts.map((p) => p.map((v) => v.toFixed(1)).join(' ')).join('L') + 'Z';
  }
  /* Cada estado tem a sua forma: o formato já diz se está tudo bem. */
  const ESTADOS = {
    conectado: { tom: 'ok', ic: 'check', f: [1, 0] }, conectando: { tom: 'espera', ic: 'spin', f: [1, 0] }, reconectando: { tom: 'espera', ic: 'spin', f: [1, 0] },
    desconectado: { tom: 'off', ic: 'pause', f: [1, 0] }, expirada: { tom: 'erro', ic: 'warn', f: [1, 0] }, recusada: { tom: 'erro', ic: 'warn', f: [1, 0] }, pausado: { tom: 'aviso', ic: 'battery', f: [1, 0] },
  };
  const COR = ['cobalto', 'verde'];
  const PADRAO = { tema: 'sistema', acento: 'cobalto', texto: 'm', dens: 'conf', vista: 'lista', mov: 'normal', blocos: { checklist: true, recentes: true, notif: true } };
  const carregar = () => { try { const j = JSON.parse(localStorage.getItem('bc-d') || '{}'); return { ...PADRAO, ...j, blocos: { ...PADRAO.blocos, ...(j.blocos || {}) } }; } catch { return structuredClone(PADRAO); } };

  const S = {
    tela: 'boas', sub: null, ciente: false, estado: 'conectado', bateria: 'restrita', aba: 'codigo', passo: 1, numero: '', codigo: '', conectou: false,
    pacote: 'fig', busca: '', filtro: 'todos', aberto: null, folha: null, mexeuCmds: false, menuEditado: false, prevAmpla: false,
    bot: { silencio: false, de: '22:00', ate: '07:00', limite: 0, notif: true, sync: true }, rep: { tipo: 'bug', texto: '', info: true }, prefixo: '!', abertura: t('menu.padrao'), cfg: carregar(), desfazer: null,
    secoes: PACOTES.filter((p) => !p.futuro).map((p) => ({ id: p.id, nome: t('pk.' + p.id), vis: true })),
  };
  const ABERTURA0 = S.abertura;
  const cmd = (k) => PACOTES.flatMap((p) => p.cmds).find((c) => c.k === k);
  const ligados = () => PACOTES.flatMap((p) => p.cmds).filter((c) => c.on).length;
  const totalCmds = () => PACOTES.flatMap((p) => p.cmds).length;
  const mq = matchMedia('(prefers-color-scheme: dark)');
  mq.addEventListener?.('change', () => { if (S.cfg.tema === 'sistema') aplicar(); });
  function aplicar() {
    const h = document.documentElement, c = S.cfg;
    if (!COR.includes(c.acento)) c.acento = 'cobalto';
    h.dataset.tema = c.tema === 'sistema' ? (mq.matches ? 'dark' : 'light') : c.tema === 'escuro' ? 'dark' : 'light';
    h.dataset.acento = c.acento; h.dataset.dens = c.dens; h.dataset.mov = c.mov;
    h.style.setProperty('--zoom', { p: 0.92, m: 1, g: 1.18 }[c.texto]);
    try { localStorage.setItem('bc-d', JSON.stringify(c)); } catch {}
  }

  const sw = (on, act, label) => `<button class="sw" role="switch" aria-checked="${on}" aria-label="${esc(label)}" data-act="${act}"><span class="sw-t"><span class="sw-b"></span></span></button>`;
  const selo = (st, tom, ico, grande) => { const [n, a, p] = st; return `<span class="selo selo-${tom} ${grande ? 'selo-g' : ''} ${ico === 'spin' ? 'gira' : ''} anim-${tom}"><svg class="selo-f" viewBox="0 0 120 120" aria-hidden="true"><path d="${forma(n, a, p)}"/></svg>${ic(ico, 'selo-i')}</span>`; };
  const seloSimples = (ico, tom, grande) => selo([1, 0], tom, ico, grande);
  const seg = (nome, opts, atual) => `<div class="seg" role="radiogroup" aria-label="${t('p.' + nome)}">${opts.map(([v, k]) => `<button role="radio" aria-checked="${atual === v}" class="${atual === v ? 'on' : ''}" data-act="cfg:${nome}:${v}">${t(k)}</button>`).join('')}</div>`;

  const atencao = () => (S.conectou ? (S.estado !== 'conectado' ? 1 : 0) : 0) + (S.bateria === 'restrita' ? 1 : 0);
  const TIT = { boas: 'app.nome', conectar: 'con.titulo', home: 'ini.titulo', comandos: 'cmd.titulo', menu: 'menu.titulo', plano: 'pl.titulo' };

  function cabeca() {
    const voltar = S.tela === 'conectar' ? 'boas' : S.tela === 'ajustes' ? (S.sub ? 'sub:' : 'ir:home') : '';
    return `<header class="top ${voltar ? '' : 'top-app'}">${voltar ? `<button class="ib" data-act="${voltar.includes(':') ? voltar : 'ir:' + voltar}" aria-label="${t('voltar')}">${ic('back')}</button>` : ''}<h1>${t(S.tela === 'conectar' ? 'con.titulo' : S.tela === 'ajustes' ? (S.sub ? 'aj.s.' + (S.sub === 'app' ? 'app' : S.sub) : 'aj.titulo') : 'app.nome')}</h1>
      ${S.tela === 'ajustes' ? '' : `<button class="ib" data-act="ir:ajustes" aria-label="${t('aj.titulo')}">${ic('gear')}</button>`}</header>`;
  }
  function nav() {
    const it = [['home', 'home', 'nav.inicio'], ['comandos', 'cmds', 'nav.comandos'], ['menu', 'menu', 'nav.menu'], ['plano', 'plan', 'nav.plano']], n = atencao();
    return `<nav class="nav" aria-label="Principal">${it.map(([id, i, k]) => `<button class="nv" data-act="ir:${id}" ${S.tela === id ? 'aria-current="page"' : ''}><span class="nv-i">${ic(i)}${id === 'home' && n ? `<b class="pino" aria-label="${n} ${t('nav.atencao')}">${n}</b>` : ''}</span><span class="nv-l">${t(k)}</span></button>`).join('')}</nav>`;
  }
  const simular = () => `<details class="sim"><summary>${t('est.simular')}</summary><div class="chips">${Object.keys(ESTADOS).map((e) => `<button class="chip ${S.estado === e ? 'on' : ''}" data-act="estado:${e}">${t('est.' + e)}</button>`).join('')}</div></details>`;

  /* ---------- telas ---------- */
  function boas() {
    return `<main class="tela boas"><div class="boas-hero">${seloSimples('bolt', 'ok', true)}<h1 class="gigante">${t('boas.titulo')}</h1><p class="sub">${t('boas.sub')}</p></div>
      <ul class="fatos">${[1, 2, 3].map((n) => `<li>${ic('check')}<span>${t('boas.f' + n)}</span></li>`).join('')}</ul>
      <section class="risco" aria-labelledby="rt"><h2 id="rt">${ic('warn')} ${t('boas.riscoT')}</h2><p>${t('boas.riscoD')}</p><label class="marca"><input type="checkbox" data-change="ciente" ${S.ciente ? 'checked' : ''}><span>${t('boas.ok')}</span></label></section>
      <div class="rodape"><button class="btn btn-p" data-act="ir:conectar" ${S.ciente ? '' : 'disabled'}>${t('boas.seguir')}</button><p class="legal">${t('app.aviso')}</p></div></main>`;
  }

  function qrSvg() {
    let r = '', seed = 7; const rnd = () => ((seed = (seed * 9301 + 49297) % 233280) / 233280);
    for (let y = 0; y < 21; y++) for (let x = 0; x < 21; x++) {
      const f = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13);
      const b = (px, py) => { const dx = x - px, dy = y - py; return dx === 0 || dx === 6 || dy === 0 || dy === 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4); };
      if (f ? b(x < 7 ? 0 : 14, y < 7 ? 0 : 14) : rnd() > 0.52) r += `<rect x="${x}" y="${y}" width="1" height="1"/>`;
    }
    return `<svg class="qr" viewBox="-1 -1 23 23" role="img" aria-label="${t('con.qrEx')}"><rect x="-1" y="-1" width="23" height="23" fill="#fff"/><g fill="#111">${r}</g></svg>`;
  }
  function conectar() {
    const conectando = S.estado === 'conectando', pronto = S.conectou && S.estado === 'conectado';
    const passoAtual = pronto ? 3 : S.passo;
    const stepper = S.aba === 'codigo' ? `<ol class="stepper" aria-label="${t('con.passo', { n: passoAtual })}">${[1, 2, 3].map((n) => `<li class="${n < passoAtual ? 'ok' : n === passoAtual ? 'ag' : ''}" ${n === passoAtual ? 'aria-current="step"' : ''}><span class="bol">${n < passoAtual ? ic('check') : n}</span><span class="rot">${t('con.st' + n)}</span></li>`).join('')}</ol>` : '';
    let corpo;
    if (conectando) corpo = `<div class="espera">${selo([1, 0], 'espera', 'spin', true)}<h2 class="gigante">${t('est.conectando')}</h2><p>${t('est.conectandoD')}</p><button class="btn btn-t" data-act="cancelar">${t('con.cancelar')}</button></div>`;
    else if (pronto && S.aba === 'codigo') corpo = `<div class="espera">${selo([1, 0], 'ok', 'check', true)}<h2 class="gigante">${t('con.pronto')}</h2><p>${t('con.prontoD')}</p><button class="btn btn-p" data-act="ir:home">${t('con.irInicio')}</button></div>`;
    else if (S.aba === 'qr') corpo = `<h2 class="passo">${t('con.qrT')}</h2><p>${t('con.qrD')}</p>${qrSvg()}<p class="mini">${t('con.qrEx')}</p>`;
    else if (S.passo === 1) corpo = `<h2 class="passo">${t('con.p1')}</h2><label class="campo"><span>${t('con.numero')}</span><input id="num" inputmode="tel" autocomplete="tel" placeholder="+55 86 90000-0000" value="${esc(S.numero)}"></label><button class="btn btn-p" data-act="gerar">${t('con.gerar')}</button>`;
    else corpo = `<h2 class="passo">${t('con.p2')}</h2><div class="codigo" role="group" aria-label="${S.codigo}">${[...S.codigo.replace('-', '')].map((c, i) => `${i === 4 ? '<span class="traco">-</span>' : ''}<span class="cx">${c}</span>`).join('')}</div><p class="mini">${t('con.exemplo')}</p>
      <ol class="passos">${[1, 2, 3, 4].map((n) => `<li><span class="n">${n}</span>${t('con.s' + n)}</li>`).join('')}</ol>
      <div class="linha"><button class="btn btn-t" data-act="copiar">${ic('copy')} ${t('con.copiar')}</button><button class="btn btn-t" data-act="gerar">${t('con.novo')}</button></div><button class="btn btn-p" data-act="digitei">${t('con.digitei')}</button><p class="mini">${t('con.dica')}</p>`;
    return `<main class="tela conectar"><div class="abas" role="tablist">${['codigo', 'qr'].map((a) => `<button role="tab" aria-selected="${S.aba === a}" class="aba" data-act="aba:${a}">${t('con.' + a)}</button>`).join('')}</div>${stepper}<div class="bloco-con">${corpo}</div>${simular()}</main>`;
  }

  function passosCk() {
    return [
      { id: 'conectar', ok: S.conectou && S.estado !== 'expirada', ir: 'conectar', ic: 'link' },
      { id: 'bateria', ok: S.bateria === 'ok', ir: 'folha:bateria', ic: 'battery' },
      { id: 'comandos', ok: S.mexeuCmds, ir: 'comandos', ic: 'cmds' },
      { id: 'menu', ok: S.menuEditado, ir: 'menu', ic: 'menu' },
    ];
  }
  I.link = 'M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1';
  function checklist() {
    const ps = passosCk(), feitos = ps.filter((p) => p.ok).length, R = 22, C = 2 * Math.PI * R;
    return `<section class="ck" aria-labelledby="ckt"><div class="ck-h"><svg class="anel" viewBox="0 0 56 56" aria-hidden="true"><circle cx="28" cy="28" r="${R}" class="trilho"/><circle cx="28" cy="28" r="${R}" class="prog" style="stroke-dasharray:${C};stroke-dashoffset:${C * (1 - feitos / ps.length)}"/></svg>
      <div><h2 id="ckt">${feitos === ps.length ? t('ck.tudo') : t('ck.titulo')}</h2><p class="mini">${t('ck.n', { n: feitos, m: ps.length })}</p></div></div>
      ${feitos === ps.length ? '' : `<ul class="ck-l">${ps.map((p) => `<li><button class="ck-i ${p.ok ? 'feito' : ''}" data-act="${p.ir.includes(':') ? p.ir : 'ir:' + p.ir}"><span class="ck-c">${p.ok ? ic('check') : ic(p.ic)}</span><span class="ck-t">${t('ck.' + p.id)}</span>${p.ok ? `<em class="tag">${t('ck.feito')}</em>` : ic('chev', 'ck-s')}</button></li>`).join('')}</ul>`}</section>`;
  }
  function inicio() {
    const e = S.estado, E = ESTADOS[e], n = 3, B = S.cfg.blocos;
    const acao = { conectado: 'estado:desconectado', conectando: 'estado:desconectado', reconectando: 'estado:desconectado', desconectado: 'estado:conectado', expirada: 'ir:conectar', recusada: 'toast', pausado: 'estado:conectado' }[e];
    return `<main class="tela inicio"><section class="hero hero-${E.tom}" aria-live="polite">${selo(E.f, E.tom, E.ic, true)}<div class="hero-t"><h2 class="gigante">${t('est.' + e)}</h2><p>${t('est.' + e + 'D', { n })}</p></div><button class="btn btn-p hero-a" data-act="${acao}">${t('est.' + e + 'A')}</button></section>
      ${B.checklist ? checklist() : ''}
      <section class="numeros"><div class="num"><span class="v" data-conta="${n}">${n}</span><span class="l">${t('ini.grupos')}</span></div>
        <button class="num num-b" data-act="ir:comandos"><span class="v"><span data-conta="${ligados()}">${ligados()}</span><small> ${t('ini.de')} ${totalCmds()}</small></span><span class="l">${t('ini.comandos')} ${ic('chev', 'mini-ic')}</span></button>
        <div class="num num-w"><span class="v mono">+55 •• •••• 4821</span><span class="l">${t('ini.numero')} · ${t('ini.exemplo')}</span></div></section>
      ${B.recentes ? `<section><h2 class="sec">${t('ini.recentes')} <small>${t('ini.exemplo')}</small></h2><ul class="lista">${[1, 2, 3, 4].map((i) => `<li><span>${t('u.' + i)}</span><time>${t('tempo.min', { n: i * 3 })}</time></li>`).join('')}</ul></section>` : ''}
      ${B.notif ? `<section aria-label="${t('ini.notif')}"><h2 class="sec">${t('ini.notif')} <small>${t('ini.exemplo')}</small></h2><div class="notif-c"><span class="notif-i">${ic('bolt')}</span><div><b>${t('ini.notifT')}</b><br>${t('ini.notifD', { n })}</div></div></section>` : ''}
      ${simular()}</main>`;
  }

  function lista() {
    const q = S.busca.trim().toLowerCase();
    let cs = q ? PACOTES.flatMap((p) => p.cmds.map((c) => ({ c, pk: p }))).filter(({ c }) => (t('c.' + c.k) + ' ' + c.aliases.join(' ') + ' ' + c.k).toLowerCase().includes(q))
      : PACOTES.find((p) => p.id === S.pacote).cmds.map((c) => ({ c, pk: PACOTES.find((p) => p.id === S.pacote) }));
    if (S.filtro === 'on') cs = cs.filter(({ c }) => c.on); if (S.filtro === 'off') cs = cs.filter(({ c }) => !c.on);
    return cs;
  }
  function comandos() {
    const q = S.busca.trim(), pk = PACOTES.find((p) => p.id === S.pacote), cs = lista(), todosOn = pk.cmds.every((c) => c.on), grade = S.cfg.vista === 'grade';
    const linhas = cs.map(({ c, pk: p }) => `<li class="cmd k-${p.id}"><button class="cmd-b" data-act="abrir:${c.k}"><span class="cmd-ic">${ic(p.id)}</span><span class="cmd-tx"><span class="cmd-n"><b class="mono">${esc(S.prefixo + c.aliases[0])}</b>${c.admin ? `<em class="tag">${t('cmd.admins')}</em>` : ''}</span><span class="cmd-d">${t('c.' + c.k)}</span></span></button>${p.futuro ? `<span class="tag fut">${t('cmd.futuro')}</span>` : sw(c.on, 'ligar:' + c.k, S.prefixo + c.aliases[0])}</li>`).join('');
    return `<main class="tela comandos"><div class="cola"><label class="busca">${ic('search')}<input id="busca" type="search" placeholder="${t('cmd.busca')}" aria-label="${t('cmd.busca')}" value="${esc(S.busca)}"></label>
      ${q ? '' : `<div class="pacotes" role="tablist">${PACOTES.map((p) => { const on = p.cmds.filter((c) => c.on).length; return `<button role="tab" aria-selected="${S.pacote === p.id}" class="pk k-${p.id} ${S.pacote === p.id ? 'on' : ''}" data-act="pacote:${p.id}"><span class="pk-i">${ic(p.id)}</span><span>${t('pk.' + p.id)}</span><b class="pk-n">${on}/${p.cmds.length}</b></button>`; }).join('')}</div>`}</div>
      <div class="barra-f"><div class="seg seg-m" role="radiogroup" aria-label="Filtro">${[['todos', 'cmd.f.todos'], ['on', 'cmd.f.on'], ['off', 'cmd.f.off']].map(([v, k]) => `<button role="radio" aria-checked="${S.filtro === v}" class="${S.filtro === v ? 'on' : ''}" data-act="filtro:${v}">${t(k)}</button>`).join('')}</div>
        <button class="ib vista" data-act="vista" aria-label="${t('cmd.view')}">${ic(grade ? 'list' : 'grid')}</button></div>
      ${q || pk.futuro ? '' : `<div class="pk-h k-${pk.id}"><span class="cmd-ic">${ic(pk.id)}</span><div><h2>${t('pk.' + pk.id)}</h2><p class="mini">${t('cmd.ligadosN', { n: pk.cmds.filter((c) => c.on).length, m: pk.cmds.length })}</p></div><span class="rot2">${t('cmd.pacoteTudo')}</span>${sw(todosOn, 'pacote-tudo', t('cmd.pacoteTudo'))}</div>`}
      ${cs.length ? `<ul class="cmds ${grade ? 'grade' : ''}">${linhas}</ul>` : `<div class="vazio">${seloSimples('search', 'off', true)}<p>${q ? t('cmd.vazio') : t('cmd.nenhum')}</p></div>`}</main>`;
  }

  function previa() {
    const corpo = S.secoes.filter((s) => s.vis).map((s) => {
      const cs = PACOTES.find((p) => p.id === s.id).cmds.filter((c) => c.on);
      return cs.length ? `<div class="bs"><b>${esc(s.nome || '…')}</b>${cs.map((c) => `<button class="cl mono" data-act="abrir:${c.k}">${esc(S.prefixo + c.aliases[0])}</button>`).join('')}</div>` : '';
    }).join('');
    return `<div class="chat"><div class="bolha eu"><span class="mono">${esc(S.prefixo)}menu</span></div><div class="bolha bot"><p>${esc(S.abertura)}</p>${corpo}<p class="rodape-b">${t('menu.chamar')}</p></div></div>`;
  }
  function menuTela() {
    return `<main class="tela menu"><section class="previa ${S.prevAmpla ? 'ampla' : ''}"><div class="previa-h"><h2 class="sec">${t('menu.previa')}</h2><button class="btn btn-t mini-b" data-act="ampliar" aria-expanded="${S.prevAmpla}">${t(S.prevAmpla ? 'menu.reduzir' : 'menu.ampliar')}</button></div><div id="prev">${previa()}</div><p class="mini dica">${t('menu.toque')}</p></section>
      <section class="editor"><div class="ed-l"><span class="rot" id="rp">${t('menu.prefixo')}</span><div class="seg" role="radiogroup" aria-labelledby="rp">${['!', '.', '/'].map((p) => `<button role="radio" aria-checked="${S.prefixo === p}" class="${S.prefixo === p ? 'on' : ''}" data-act="prefixo:${p}"><span class="mono">${p}</span></button>`).join('')}</div></div>
      <label class="campo"><span>${t('menu.abertura')}</span><textarea id="abertura" rows="2">${esc(S.abertura)}</textarea></label>
      <h2 class="sec">${t('menu.secoes')}</h2><ul class="secs">${S.secoes.map((s, i) => `<li class="sec-i k-${s.id}"><button class="arrasto" aria-label="${t('menu.arrastar')}: ${esc(s.nome)}" data-i="${i}">${ic('grip', 'grip')}</button><span class="cmd-ic mini-k">${ic(s.id)}</span><label class="campo campo-s"><span class="sr">${t('menu.secaoNome')}</span><input data-sec="${i}" value="${esc(s.nome)}" aria-label="${t('menu.secaoNome')}"></label>
        ${sw(s.vis, 'vis:' + i, t('menu.mostrar') + ': ' + s.nome)}</li>`).join('')}</ul>
      <button class="btn btn-t" data-act="menu-padrao">${t('menu.restaurar')}</button></section></main>`;
  }

  const lin = (icone, titulo, desc, fim, act, extra = '') => `<${act ? 'button' : 'div'} class="lin ${extra}" ${act ? `data-act="${act}"` : ''}><span class="lin-i">${ic(icone)}</span><span class="lin-t"><b>${titulo}</b>${desc ? `<small>${desc}</small>` : ''}</span>${fim || (act ? ic('chev', 'lin-s') : '')}</${act ? 'button' : 'div'}>`;
  const grupoAj = (titulo, corpo) => `<section><h2 class="sec">${titulo}</h2><div class="lins">${corpo}</div></section>`;
  const SUBS = ['bot', 'dados', 'ajuda', 'sobre'];
  function ajustes() {
    if (S.sub) return ajSub(S.sub);
    const cat = (ico, titulo, desc, act, extra = '') => lin(ico, titulo, desc, '', act, 'cat ' + extra);
    const g = (titulo, corpo) => `<section class="g"><h2 class="sec">${titulo}</h2><div class="lins">${corpo}</div></section>`;
    return `<main class="tela ajustes ajustes-m">
      ${g(t('aj.s.conta'), cat('user', '{e-mail}', t('aj.planoD', { dias: '{dias}' }), 'ir:plano'))}
      ${g(t('aj.g.geral'), cat('phone', t('aj.s.bot'), t('aj.d.bot'), 'sub:bot') + cat('cloud', t('aj.s.dados'), t('aj.d.dados'), 'sub:dados') + cat('palette', t('aj.s.app'), t('aj.d.app'), 'folha:pers'))}
      ${g(t('aj.g.suporte'), cat('help', t('aj.s.ajuda'), t('aj.d.ajuda'), 'sub:ajuda') + cat('info', t('aj.s.sobre'), t('aj.d.sobre'), 'sub:sobre'))}
      ${g(t('aj.g.sessao'), cat('logout', t('aj.sair'), '', 'toast') + cat('phone', t('aj.desconectar'), t('aj.desconectarD'), 'folha:conf-sessao', 'perigo'))}
    </main>`;
  }
  function ajSub(id) {
    const B = S.bot, bat = S.bateria === 'restrita', g = (titulo, corpo) => `<section class="g"><h2 class="sec">${titulo}</h2><div class="lins">${corpo}</div></section>`;
    let corpo = '';
    if (id === 'bot') corpo =
      g(t('aj.g.numero'), lin('phone', t('aj.numero'), t('aj.numeroD'), '', '')) +
      g(t('aj.g.respostas'), lin('menu', t('aj.prefixo'), `${t('menu.prefixo')}: <span class="mono">${esc(S.prefixo)}</span>`, '', 'ir:menu') + lin('help', t('aj.idiomaBot'), t('aj.idiomaBotD'), '', '') +
        `<div class="lin"><span class="lin-i">${ic('fig')}</span><span class="lin-t"><b>${t('aj.limite')}</b><small>${B.limite ? t('aj.limiteN', { n: B.limite }) : t('aj.semLimite')}</small></span><span class="passo-n"><button class="ib" data-act="limite:-1" aria-label="${t('aj.menos')}" ${B.limite === 0 ? 'disabled' : ''}>${ic('minus')}</button><b>${B.limite || '∞'}</b><button class="ib" data-act="limite:1" aria-label="${t('aj.mais')}">${ic('plus')}</button></span></div>`) +
      g(t('aj.g.avisos'), lin('moon', t('aj.silencio'), t('aj.silencioD'), sw(B.silencio, 'bot:silencio', t('aj.silencio')), '') +
        (B.silencio ? `<div class="lin-h"><label class="campo campo-s"><span>${t('aj.de')}</span><input id="sil-de" type="time" value="${B.de}"></label><label class="campo campo-s"><span>${t('aj.ate')}</span><input id="sil-ate" type="time" value="${B.ate}"></label></div>` : '') +
        lin('bolt', t('aj.notif'), t('aj.notifD'), sw(B.notif, 'bot:notif', t('aj.notif')), '')) +
      g(t('aj.bateria'), lin('battery', t('aj.bateria'), bat ? t('ini.bateriaT') : t('aj.bateriaOk'), '', bat ? 'folha:bateria' : '', bat ? 'aviso' : ''));
    if (id === 'dados') corpo =
      g(t('aj.g.local'), `<div class="onde"><div><span class="onde-i">${ic('phone')}</span><b>${t('aj.aparelho')}</b><p>${t('aj.aparelhoD')}</p></div><div><span class="onde-i">${ic('cloud')}</span><b>${t('aj.nuvem')}</b><p>${t('aj.nuvemD')}</p></div></div>`) +
      g(t('aj.g.copia'), lin('sync', t('aj.sync'), t('aj.syncD', { quando: '{quando}' }), sw(B.sync, 'bot:sync', t('aj.sync')), '') + lin('download', t('aj.exportar'), t('aj.exportarD'), '', 'toast-nc') + lin('upload', t('aj.importar'), t('aj.importarD'), '', 'toast-nc') + `<p class="aviso-b">${t('aj.backupAviso')}</p>`) +
      g(t('aj.g.espaco'), lin('file', t('aj.cache'), t('aj.cacheD', { n: '{n}' }), `<button class="btn btn-t mini-b" data-act="toast-nc">${t('aj.limpar')}</button>`, '')) +
      g(t('aj.g.apagar'), lin('trash', t('aj.apagar'), t('aj.apagarD'), '', 'folha:conf-tudo', 'perigo'));
    if (id === 'ajuda') corpo =
      g(t('aj.s.ajuda'), lin('help', t('aj.central'), '', '', 'toast-nc') + lin('bug', t('aj.reportar'), t('aj.reportarD'), '', 'folha:reportar') + lin('mail', t('aj.contato'), '{e-mail de suporte}', '', '')) +
      g(t('aj.privacidade'), lin('shield', t('aj.privacidade'), t('aj.privacidadeD'), '', 'folha:privacidade') + lin('file', t('aj.termos'), '', '', 'toast-nc'));
    if (id === 'sobre') corpo = g(t('aj.s.sobre'), lin('info', t('aj.versao'), '{versão}', '', '') + lin('file', t('aj.licencas'), '', '', 'toast-nc') + `<p class="aviso-b">${t('app.aviso')}</p>`);
    return `<main class="tela ajustes">${corpo}</main>`;
  }
  function plano() {
    return `<main class="tela plano"><section class="cartao teste-c"><h2 class="sec">${t('pl.teste')}</h2><p class="gigante">${t('pl.restam', { dias: '{dias}' })}</p><div class="barra"><span style="width:40%"></span></div></section>
      <section class="cartao pro-c"><h2 class="sec">${t('pl.pro')}</h2><p class="gigante">${t('pl.preco')}</p><ul class="fatos">${[1, 2, 3].map((n) => `<li>${ic('check')}<span>${t('pl.r' + n)}</span></li>`).join('')}</ul><h3>${t('pl.pagar')}</h3><p>${t('pl.pagarD')}</p><button class="btn btn-p" data-act="toast">${t('pl.assinar')}</button></section><p class="mini">${t('pl.nota')}</p></main>`;
  }

  /* ---------- folhas ---------- */
  const sheet = (titulo, corpo) => `<div class="veu" data-act="fechar"></div><div class="folha" role="dialog" aria-modal="true" aria-label="${titulo.replace(/<[^>]+>/g, '')}"><div class="alca"></div><div class="folha-h"><h2>${titulo}</h2><button class="ib" data-act="fechar" aria-label="${t('fechar')}">${ic('x')}</button></div><div class="folha-c">${corpo}</div></div>`;
  function folha() {
    const c = S.cfg;
    if (S.folha === 'bateria') return sheet(t('ini.bateriaT'), `<p>${t('ini.bateriaD')}</p><ol class="passos">${[1, 2, 3].map((n) => `<li><span class="n">${n}</span>${t('ini.bateriaS' + n)}</li>`).join('')}</ol><button class="btn btn-p" data-act="bateriaok">${t('ini.bateriaOk')}</button>`);
    if (S.folha === 'reportar') return sheet(t('aj.reportar'), `<div class="seg" role="radiogroup" aria-label="${t('aj.tipo')}">${[['bug', 'aj.tipoBug'], ['ideia', 'aj.tipoIdeia']].map(([v, k]) => `<button role="radio" aria-checked="${S.rep.tipo === v}" class="${S.rep.tipo === v ? 'on' : ''}" data-act="rep:${v}">${t(k)}</button>`).join('')}</div>
      <label class="campo"><span>${t('aj.oQue')}</span><textarea id="rep-texto" rows="4" placeholder="${t('aj.oQueDica')}">${esc(S.rep.texto)}</textarea></label>
      <div class="linha-sw"><span>${t('aj.incluirInfo')}</span>${sw(S.rep.info, 'rep-info', t('aj.incluirInfo'))}</div><p class="mini">${t('aj.semMsgs')}</p>
      <button class="btn btn-p" data-act="rep-enviar" ${S.rep.texto.trim() ? '' : 'disabled'}>${t('aj.enviar')}</button>`);
    if (S.folha === 'privacidade') return sheet(t('aj.privacidade'), `<div class="onde onde-v"><div><span class="onde-i">${ic('phone')}</span><b>${t('aj.aparelho')}</b><p>${t('aj.aparelhoD')}</p></div><div><span class="onde-i">${ic('cloud')}</span><b>${t('aj.nuvem')}</b><p>${t('aj.nuvemD')}</p></div></div>
      <h3>${t('aj.comoApagar')}</h3><p>${t('aj.comoApagarD')}</p><button class="btn btn-t perigo-b" data-act="folha:conf-tudo">${t('aj.apagar')}</button>`);
    if (S.folha === 'conf-sessao' || S.folha === 'conf-tudo') { const tudo = S.folha === 'conf-tudo'; return sheet(t(tudo ? 'aj.apagarQ' : 'aj.desconectarQ'), `<p>${t(tudo ? 'aj.apagarC' : 'aj.desconectarC')}</p><div class="linha"><button class="btn btn-perigo" data-act="${tudo ? 'apagar-tudo' : 'desconectar'}">${t(tudo ? 'aj.apagarB' : 'aj.desconectarB')}</button><button class="btn btn-t" data-act="fechar">${t('con.cancelar')}</button></div>`); }
    if (S.folha === 'pers') return sheet(t('p.titulo'), `
      <div class="ed-l"><span class="rot">${t('p.tema')}</span>${seg('tema', [['sistema', 'p.sistema'], ['claro', 'p.claro'], ['escuro', 'p.escuro']], c.tema)}</div>
      <div class="ed-l"><span class="rot" id="rc">${t('p.cor')}</span><div class="cores" role="radiogroup" aria-labelledby="rc">${COR.map((k) => `<button class="cor cor-${k}" role="radio" aria-checked="${c.acento === k}" aria-label="${t('cor.' + k)}" data-act="cfg:acento:${k}"><span class="cor-d">${c.acento === k ? ic('check') : ''}</span><span class="cor-n">${t('cor.' + k)}</span></button>`).join('')}</div></div>
      <div class="ed-l"><span class="rot">${t('p.texto')}</span>${seg('texto', [['p', 'tx.p'], ['m', 'tx.m'], ['g', 'tx.g']], c.texto)}</div>
      <div class="ed-l"><span class="rot">${t('p.dens')}</span>${seg('dens', [['conf', 'p.conf'], ['comp', 'p.comp']], c.dens)}</div>
      <div class="ed-l"><span class="rot">${t('p.cmds')}</span>${seg('vista', [['lista', 'p.lista'], ['grade', 'p.grade']], c.vista)}</div>
      <div class="ed-l"><span class="rot">${t('p.mov')}</span>${seg('mov', [['normal', 'p.normal'], ['reduzido', 'p.reduz']], c.mov)}</div>
      <div class="ed-l"><span class="rot">${t('p.inicio')}</span>${['checklist', 'recentes', 'notif'].map((b) => `<div class="linha-sw"><span>${t('b.' + b)}</span>${sw(c.blocos[b], 'bloco:' + b, t('b.' + b))}</div>`).join('')}</div>
      <div class="ed-l"><span class="rot">${t('p.idioma')}</span><p class="mini">${t('p.idiomaD')}</p></div>
      <div class="linha"><button class="btn btn-t" data-act="cfg-padrao">${t('p.restaurar')}</button><button class="btn btn-p" data-act="fechar">${t('pronto')}</button></div>`);
    if (S.aberto) {
      const k = cmd(S.aberto), g = GRUPOS.map((x) => `<li class="linha-sw"><span>${t('g.' + x)}</span>${sw(k.grupos[x], 'grupo:' + x, t('g.' + x))}</li>`).join('');
      return sheet(`<span class="mono">${esc(S.prefixo + k.aliases[0])}</span>`, `<p>${t('c.' + k.k)}</p><div class="linha-sw"><span>${t('cmd.ligado')}</span>${sw(k.on, 'ligar:' + k.k, t('cmd.ligado'))}</div>
        <div class="ed-l"><span class="rot" id="rq">${t('cmd.quem')}</span><div class="seg" role="radiogroup" aria-labelledby="rq"><button role="radio" aria-checked="${!k.admin}" class="${!k.admin ? 'on' : ''}" data-act="quem:todos">${t('cmd.todos')}</button><button role="radio" aria-checked="${k.admin}" class="${k.admin ? 'on' : ''}" data-act="quem:admin">${t('cmd.admins')}</button></div></div>
        <h3>${t('cmd.apelidos')}</h3><div class="chips">${k.aliases.map((a, i) => `<span class="chip ap"><span class="mono">${esc(S.prefixo + a)}</span>${k.aliases.length > 1 ? `<button class="ib mini-ib" data-act="tirar:${i}" aria-label="${t('cmd.remover')} ${esc(a)}">${ic('x')}</button>` : ''}</span>`).join('')}</div>
        <div class="linha"><label class="campo campo-s"><span class="sr">${t('cmd.novoApelido')}</span><input id="novoap" placeholder="${t('cmd.novoApelido')}" aria-label="${t('cmd.novoApelido')}" maxlength="16"></label><button class="btn btn-t" data-act="addap">${ic('plus')} ${t('cmd.add')}</button></div>
        <h3>${t('cmd.grupos')} <small>${t('ini.exemplo')}</small></h3><ul class="grupos-l">${g}</ul><button class="btn btn-p" data-act="fechar">${t('pronto')}</button>`);
    }
    return '';
  }

  /* ---------- render ---------- */
  function conta(el) {
    const fim = +el.dataset.conta; if (S.cfg.mov === 'reduzido' || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const t0 = performance.now(); const passo = (t1) => { const p = Math.min(1, (t1 - t0) / 700); el.textContent = Math.round(fim * (1 - (1 - p) ** 3)); if (p < 1) requestAnimationFrame(passo); }; requestAnimationFrame(passo);
  }
  function render(foco) {
    const rolagem = $('.tela')?.scrollTop || 0, mudou = render.t !== S.tela; render.t = S.tela; aplicar();
    const tela = { boas, conectar, home: inicio, comandos, menu: menuTela, plano, ajustes }[S.tela](), comNav = ['home', 'comandos', 'menu', 'plano', 'ajustes'].includes(S.tela);
    $('#app').innerHTML = `${S.tela === 'boas' ? '' : cabeca()}${tela}${comNav ? nav() : ''}<div id="toast" class="toast" role="status" aria-live="polite"></div>${folha()}`;
    const tl = $('.tela'); if (tl) { if (mudou) { tl.classList.add('entra'); if (S.tela === 'home') document.querySelectorAll('[data-conta]').forEach(conta); } else tl.scrollTop = rolagem; }
    if (S.folha || S.aberto) $('.folha button, .folha input')?.focus();
    if (foco) { const el = $(foco); if (el) { el.focus(); el.setSelectionRange?.(el.value.length, el.value.length); } }
  }
  function toast(m, desfazer) {
    const el = $('#toast'); if (!el) return; S.desfazer = desfazer || null;
    el.innerHTML = `<span>${esc(m)}</span>${desfazer ? `<button class="toast-b" data-act="desfazer">${ic('undo')} ${t('cmd.desfazer')}</button>` : ''}`;
    el.classList.add('v'); clearTimeout(toast.t); toast.t = setTimeout(() => el.classList.remove('v'), desfazer ? 4500 : 1800);
  }
  const gerarCodigo = () => { const a = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; let s = ''; for (let i = 0; i < 8; i++) s += a[Math.floor(Math.random() * a.length)]; return s.slice(0, 4) + '-' + s.slice(4); };
  const nomeCmd = (c) => S.prefixo + c.aliases[0];

  document.addEventListener('click', (ev) => {
    const el = ev.target.closest('[data-act]'); if (!el || el.disabled) return;
    const [a, ...r] = el.dataset.act.split(':'), p = r.join(':');
    switch (a) {
      case 'sub': S.sub = p || null; render(); break;
      case 'ir': S.sub = null; S.tela = p; S.folha = null; S.aberto = null; if (p === 'conectar' && S.estado === 'conectando') S.estado = 'desconectado'; render(); break;
      case 'aba': S.aba = p; render(); break;
      case 'gerar': S.numero = $('#num')?.value ?? S.numero; S.codigo = gerarCodigo(); S.passo = 2; render(); break;
      case 'copiar': navigator.clipboard?.writeText(S.codigo).catch(() => {}); toast(t('con.copiado')); break;
      case 'digitei': S.estado = 'conectando'; render(); setTimeout(() => { if (S.estado === 'conectando') { S.estado = 'conectado'; S.conectou = true; S.passo = 1; render(); } }, 1600); break;
      case 'cancelar': S.estado = 'desconectado'; S.passo = 1; render(); break;
      case 'estado': S.estado = p; if (p !== 'desconectado' && p !== 'conectando') S.conectou = true; render(); break;
      case 'toast': toast(S.tela === 'plano' ? t('pl.breve') : t('toast.salvo')); break;
      case 'folha': S.folha = p; render(); break;
      case 'bateriaok': S.bateria = 'ok'; S.folha = null; render(); break;
      case 'fechar': S.folha = null; S.aberto = null; render(); break;
      case 'pacote': S.pacote = p; render(); break;
      case 'filtro': S.filtro = p; render(); break;
      case 'vista': S.cfg.vista = S.cfg.vista === 'grade' ? 'lista' : 'grade'; render(); break;
      case 'abrir': S.aberto = p; render(); break;
      case 'ligar': { const c = cmd(p); c.on = !c.on; S.mexeuCmds = true; render(); break; }
      case 'pacote-tudo': { const pk = PACOTES.find((x) => x.id === S.pacote), alvo = !pk.cmds.every((c) => c.on); pk.cmds.forEach((c) => { c.on = alvo; }); S.mexeuCmds = true; render(); break; }
      case 'quem': cmd(S.aberto).admin = p === 'admin'; render(); break;
      case 'grupo': { const c = cmd(S.aberto); c.grupos[p] = !c.grupos[p]; render(); break; }
      case 'tirar': { const c = cmd(S.aberto); if (c.aliases.length > 1) c.aliases.splice(+p, 1); S.mexeuCmds = true; render(); break; }
      case 'addap': { const v = ($('#novoap').value || '').trim().toLowerCase().replace(/[^a-z0-9]/g, ''), c = cmd(S.aberto); if (v && !c.aliases.includes(v)) c.aliases.push(v); S.mexeuCmds = true; render('#novoap'); break; }
      case 'prefixo': S.prefixo = p; S.menuEditado = true; render(); break;
      case 'subir': case 'descer': { const i = +p, j = a === 'subir' ? i - 1 : i + 1;[S.secoes[i], S.secoes[j]] = [S.secoes[j], S.secoes[i]]; S.menuEditado = true; render(); break; }
      case 'vis': S.secoes[+p].vis = !S.secoes[+p].vis; S.menuEditado = true; render(); break;
      case 'ampliar': S.prevAmpla = !S.prevAmpla; render(); break;
      case 'menu-padrao': S.abertura = ABERTURA0; S.prefixo = '!'; S.secoes = PACOTES.filter((x) => !x.futuro).map((x) => ({ id: x.id, nome: t('pk.' + x.id), vis: true })); render(); break;
      case 'cfg': { const [k, ...v] = p.split(':'); S.cfg[k] = v.join(':'); render(); break; }
      case 'bloco': S.cfg.blocos[p] = !S.cfg.blocos[p]; render(); break;
      case 'bot': S.bot[p] = !S.bot[p]; render(); break;
      case 'limite': S.bot.limite = Math.max(0, S.bot.limite + +p); render(); break;
      case 'toast-nc': toast(t('aj.naoConstruido')); break;
      case 'rep': S.rep.tipo = p; render('#rep-texto'); break;
      case 'rep-info': S.rep.info = !S.rep.info; render(); break;
      case 'rep-enviar': S.folha = null; S.rep = { tipo: 'bug', texto: '', info: true }; render(); toast(t('aj.enviado')); break;
      case 'desconectar': S.folha = null; S.estado = 'desconectado'; S.conectou = false; S.passo = 1; render(); toast(t('aj.desconectado')); break;
      case 'apagar-tudo': S.folha = null; S.estado = 'desconectado'; S.conectou = false; S.passo = 1; S.ciente = false; S.tela = 'boas'; render(); break;
      case 'cfg-padrao': S.cfg = structuredClone(PADRAO); render(); break;
    }
  });
  document.addEventListener('change', (ev) => { if (ev.target.dataset.change === 'ciente') { S.ciente = ev.target.checked; render(); $('.marca input')?.focus(); } });
  document.addEventListener('input', (ev) => {
    const el = ev.target;
    if (el.id === 'busca') { S.busca = el.value; render('#busca'); }
    else if (el.id === 'abertura') { S.abertura = el.value; S.menuEditado = true; $('#prev').innerHTML = previa(); }
    else if (el.dataset.sec !== undefined) { S.secoes[+el.dataset.sec].nome = el.value; S.menuEditado = true; $('#prev').innerHTML = previa(); }
    else if (el.id === 'num') S.numero = el.value;
    else if (el.id === 'sil-de') S.bot.de = el.value; else if (el.id === 'sil-ate') S.bot.ate = el.value;
    else if (el.id === 'rep-texto') { S.rep.texto = el.value; const b = $('[data-act="rep-enviar"]'); if (b) b.disabled = !el.value.trim(); }
  });
  document.addEventListener('keydown', (ev) => { if (ev.key === 'Escape' && (S.folha || S.aberto)) { S.folha = null; S.aberto = null; render(); } });
  /* arrastar para reordenar as seções do menu (setas do teclado também funcionam na alça) */
  let drag = null;
  document.addEventListener('pointerdown', (ev) => {
    const h = ev.target.closest('.arrasto'); if (!h) return; ev.preventDefault();
    const lis = [...document.querySelectorAll('.sec-i')], rects = lis.map((l) => l.getBoundingClientRect()), li = h.closest('.sec-i'), i = lis.indexOf(li);
    drag = { li, lis, rects, i, j: i, y0: ev.clientY, h: rects[i].height + 8 }; li.classList.add('arrastando'); h.setPointerCapture(ev.pointerId);
  });
  document.addEventListener('pointermove', (ev) => {
    if (!drag) return; const d = drag, dy = ev.clientY - d.y0; d.li.style.transform = `translateY(${dy}px)`;
    const cy = d.rects[d.i].top + d.rects[d.i].height / 2 + dy; let j = d.i;
    d.rects.forEach((r, k) => { const m = r.top + r.height / 2; if (k > d.i && cy > m) j = Math.max(j, k); if (k < d.i && cy < m) j = Math.min(j, k); });
    d.j = j; d.lis.forEach((l, k) => { if (k === d.i) return; l.style.transform = `translateY(${d.j > d.i && k > d.i && k <= d.j ? -d.h : d.j < d.i && k < d.i && k >= d.j ? d.h : 0}px)`; });
  });
  const soltar = () => { if (!drag) return; const { i, j } = drag; drag = null; if (i !== j) { const [m] = S.secoes.splice(i, 1); S.secoes.splice(j, 0, m); S.menuEditado = true; } render(); if (i !== j) $(`.sec-i:nth-child(${j + 1}) .arrasto`)?.focus(); };
  document.addEventListener('pointerup', soltar); document.addEventListener('pointercancel', soltar);
  document.addEventListener('keydown', (ev) => {
    const h = ev.target.closest?.('.arrasto'); if (!h || (ev.key !== 'ArrowUp' && ev.key !== 'ArrowDown')) return; ev.preventDefault();
    const i = +h.dataset.i, j = i + (ev.key === 'ArrowUp' ? -1 : 1); if (j < 0 || j >= S.secoes.length) return;
    const [m] = S.secoes.splice(i, 1); S.secoes.splice(j, 0, m); S.menuEditado = true; render(); $(`.sec-i:nth-child(${j + 1}) .arrasto`)?.focus();
  });
  render();
})();
