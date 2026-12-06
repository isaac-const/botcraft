/* BotCraft Studio: protótipo clicável. Mesmo comportamento nas 3 direções; a aparência vem do tema.css de cada pasta.
   Não construído: telas 2 (conta), 6 (grupos), 8 (idioma), 10 (ajuda), 11 (configurações). Nada aqui fala com o WhatsApp. */
(() => {
  const V = document.body.dataset.v;
  const $ = (s, r = document) => r.querySelector(s);
  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  const I = {
    home: 'M4 11l8-7 8 7v9a1 1 0 0 1-1 1h-5v-6h-4v6H5a1 1 0 0 1-1-1z',
    cmds: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
    menu: 'M4 5h16v11H9l-5 4z',
    plan: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z',
    check: 'M5 12.5l4.5 4.5L19 7.5',
    warn: 'M12 4l9 16H3zM12 10v4M12 17v.5',
    x: 'M6 6l12 12M18 6L6 18',
    plus: 'M12 5v14M5 12h14',
    up: 'M6 14l6-6 6 6', down: 'M6 10l6 6 6-6',
    search: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4',
    copy: 'M9 9h10v11H9zM5 5h10v2M5 5v11h2',
    battery: 'M3 8h15v8H3zM18 11h3v2h-3zM6 10v4',
    moon: 'M20 14.5A8 8 0 1 1 9.5 4 6.5 6.5 0 0 0 20 14.5z',
    sun: 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.5 1.5M17.5 17.5L19 19M5 19l1.5-1.5M17.5 6.5L19 5',
    pause: 'M8 5v14M16 5v14',
    link: 'M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1',
    back: 'M15 5l-7 7 7 7',
    bolt: 'M13 3L5 13h6l-1 8 8-10h-6z',
    spin: 'M12 3a9 9 0 1 0 9 9',
  };
  const ic = (n, c = '') => `<svg class="ic ${c}" viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="${I[n]}"/></svg>`;

  /* Forma expressiva (cookie ou polígono) como caminho SVG. */
  function forma(n, amp, poly, size = 120) {
    const c = size / 2, r = (c - 2) / (1 + amp), pts = [];
    if (poly) { for (let i = 0; i < n; i++) { const a = (i / n) * 2 * Math.PI - Math.PI / 2; pts.push([c + (c - 3) * Math.cos(a), c + (c - 3) * Math.sin(a)]); } }
    else for (let d = 0; d <= 360; d += 3) { const a = (d * Math.PI) / 180, rr = r * (1 + amp * Math.cos(n * a)); pts.push([c + rr * Math.cos(a), c + rr * Math.sin(a)]); }
    return 'M' + pts.map((p) => p.map((v) => v.toFixed(1)).join(' ')).join('L') + 'Z';
  }
  const [fN, fA, fP] = (document.body.dataset.forma || '9:0.09').split(':');
  const FORMA = forma(+fN, +fA, fP === 'p');

  const ESTADOS = {
    conectado: { tom: 'ok', ic: 'check' }, conectando: { tom: 'espera', ic: 'spin' }, reconectando: { tom: 'espera', ic: 'spin' },
    desconectado: { tom: 'off', ic: 'pause' }, expirada: { tom: 'erro', ic: 'warn' }, recusada: { tom: 'erro', ic: 'warn' }, pausado: { tom: 'aviso', ic: 'battery' },
  };

  const S = {
    tela: 'boas', ciente: false, escuro: matchMedia('(prefers-color-scheme: dark)').matches,
    estado: 'conectado', bateria: 'restrita', aba: 'codigo', passo: 1, numero: '', codigo: '', pacote: 'fig', busca: '', aberto: null, folha: null,
    prefixo: '!', abertura: t('menu.padrao'),
    secoes: PACOTES.filter((p) => !p.futuro).map((p) => ({ id: p.id, nome: t('pk.' + p.id), vis: true })),
  };
  const todos = () => PACOTES.flatMap((p) => p.cmds.map((c) => ({ ...c, pk: p.id })));
  const cmd = (k) => PACOTES.flatMap((p) => p.cmds).find((c) => c.k === k);
  const ligados = () => PACOTES.flatMap((p) => p.cmds).filter((c) => c.on).length;
  const totalCmds = () => PACOTES.flatMap((p) => p.cmds).length;

  function aplicarTema() { document.documentElement.dataset.tema = S.escuro ? 'dark' : 'light'; }

  /* ---------- peças ---------- */
  const sw = (on, act, label) => `<button class="sw" role="switch" aria-checked="${on}" aria-label="${esc(label)}" data-act="${act}"><span class="sw-t"><span class="sw-b"></span></span></button>`;
  const seloForma = (iconeNome, tom, grande) => `<span class="selo selo-${tom} ${grande ? 'selo-g' : ''} ${iconeNome === 'spin' ? 'gira' : ''}"><svg class="selo-f" viewBox="0 0 120 120" aria-hidden="true"><path d="${FORMA}"/></svg>${ic(iconeNome, 'selo-i')}</span>`;

  function cabeca(titulo, voltar) {
    return `<header class="top">${voltar ? `<button class="ib" data-act="ir:${voltar}" aria-label="${t('voltar')}">${ic('back')}</button>` : '<span class="logo" aria-hidden="true"></span>'}
      <h1>${titulo}</h1><button class="ib" data-act="tema" aria-label="${t(S.escuro ? 'tema.claro' : 'tema.escuro')}">${ic(S.escuro ? 'sun' : 'moon')}</button></header>`;
  }
  function nav() {
    const it = [['home', 'home', 'nav.inicio'], ['comandos', 'cmds', 'nav.comandos'], ['menu', 'menu', 'nav.menu'], ['plano', 'plan', 'nav.plano']];
    return `<nav class="nav" aria-label="Principal">${it.map(([id, i, k]) => `<button class="nv" data-act="ir:${id}" ${S.tela === id ? 'aria-current="page"' : ''}><span class="nv-i">${ic(i)}</span><span class="nv-l">${t(k)}</span></button>`).join('')}</nav>`;
  }
  const simular = () => `<details class="sim"><summary>${t('est.simular')}</summary><div class="chips">${Object.keys(ESTADOS).map((e) => `<button class="chip ${S.estado === e ? 'on' : ''}" data-act="estado:${e}">${t('est.' + e)}</button>`).join('')}</div></details>`;

  /* ---------- telas ---------- */
  function boas() {
    return `<main class="tela boas">
      <div class="boas-hero">${seloForma('bolt', 'ok', true)}<h1 class="gigante">${t('boas.titulo')}</h1><p class="sub">${t('boas.sub')}</p></div>
      <ul class="fatos"><li>${t('boas.f1')}</li><li>${t('boas.f2')}</li><li>${t('boas.f3')}</li></ul>
      <section class="risco" aria-labelledby="rt"><h2 id="rt">${ic('warn')} ${t('boas.riscoT')}</h2><p>${t('boas.riscoD')}</p>
        <label class="marca"><input type="checkbox" data-act-change="ciente" ${S.ciente ? 'checked' : ''}><span>${t('boas.ok')}</span></label></section>
      <div class="rodape"><button class="btn btn-p" data-act="ir:conectar" ${S.ciente ? '' : 'disabled'}>${t('boas.seguir')}</button><p class="legal">${t('app.aviso')}</p></div></main>`;
  }

  function conectar() {
    const codigoTela = S.passo === 1
      ? `<h2 class="passo">${t('con.p1')}</h2><label class="campo"><span>${t('con.numero')}</span><input id="num" inputmode="tel" autocomplete="tel" placeholder="+55 86 90000-0000" value="${esc(S.numero)}"></label>
         <button class="btn btn-p" data-act="gerar">${t('con.gerar')}</button>`
      : `<h2 class="passo">${t('con.p2')}</h2>
         <div class="codigo" role="group" aria-label="${S.codigo}">${[...S.codigo.replace('-', '')].map((c, i) => `${i === 4 ? '<span class="traco">-</span>' : ''}<span class="cx">${c}</span>`).join('')}</div>
         <p class="mini">${t('con.exemplo')}</p>
         <ol class="passos">${[1, 2, 3, 4].map((n) => `<li><span class="n">${n}</span>${t('con.s' + n)}</li>`).join('')}</ol>
         <div class="linha"><button class="btn btn-t" data-act="copiar">${ic('copy')} ${t('con.copiar')}</button><button class="btn btn-t" data-act="gerar">${t('con.novo')}</button></div>
         <button class="btn btn-p" data-act="digitei">${t('con.digitei')}</button><p class="mini">${t('con.dica')}</p>`;
    const qr = `<h2 class="passo">${t('con.qrT')}</h2><p>${t('con.qrD')}</p>${qrSvg()}<p class="mini">${t('con.qrEx')}</p>`;
    const conectando = S.estado === 'conectando';
    return `<main class="tela conectar"><div class="abas" role="tablist">${['codigo', 'qr'].map((a) => `<button role="tab" aria-selected="${S.aba === a}" class="aba" data-act="aba:${a}">${t('con.' + a)}</button>`).join('')}</div>
      <div class="bloco-con">${conectando ? `<div class="espera">${seloForma('spin', 'espera', true)}<h2>${t('est.conectando')}</h2><p>${t('est.conectandoD')}</p></div>` : S.aba === 'codigo' ? codigoTela : qr}</div>${simular()}</main>`;
  }
  function qrSvg() {
    let r = '', seed = 7;
    const rnd = () => ((seed = (seed * 9301 + 49297) % 233280) / 233280);
    for (let y = 0; y < 21; y++) for (let x = 0; x < 21; x++) {
      const f = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13);
      const borda = (px, py) => { const dx = x - px, dy = y - py; return (dx === 0 || dx === 6 || dy === 0 || dy === 6) || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4); };
      const on = f ? (borda(x < 7 ? 0 : 14, y < 7 ? 0 : 14)) : rnd() > 0.52;
      if (on) r += `<rect x="${x}" y="${y}" width="1" height="1"/>`;
    }
    return `<svg class="qr" viewBox="-1 -1 23 23" role="img" aria-label="${t('con.qrEx')}"><rect x="-1" y="-1" width="23" height="23" fill="#fff"/><g fill="#111">${r}</g></svg>`;
  }

  function inicio() {
    const e = S.estado, E = ESTADOS[e], n = 3;
    const acao = { conectado: 'estado:desconectado', conectando: 'estado:desconectado', reconectando: 'estado:desconectado', desconectado: 'estado:conectado', expirada: 'ir:conectar', recusada: 'toast', pausado: 'estado:conectado' }[e];
    return `<main class="tela inicio">
      <section class="hero hero-${E.tom}" aria-live="polite">${seloForma(E.ic, E.tom, true)}<div class="hero-t"><h2 class="gigante">${t('est.' + e)}</h2><p>${t('est.' + e + 'D', { n })}</p></div>
        <button class="btn btn-p hero-a" data-act="${acao}">${t('est.' + e + 'A')}</button></section>
      ${S.bateria === 'restrita' ? `<section class="alerta"><span class="alerta-i">${ic('battery')}</span><div><h3>${t('ini.bateriaT')}</h3><p>${t('ini.bateriaD')}</p></div><button class="btn btn-t" data-act="folha:bateria">${t('ini.bateriaA')}</button></section>` : ''}
      <section class="numeros"><div class="num"><span class="v">${n}</span><span class="l">${t('ini.grupos')}</span></div>
        <div class="num"><span class="v">${ligados()}<small> ${t('ini.de')} ${totalCmds()}</small></span><span class="l">${t('ini.comandos')}</span></div>
        <div class="num num-w"><span class="v mono">+55 •• •••• 4821</span><span class="l">${t('ini.numero')} · ${t('ini.exemplo')}</span></div></section>
      <section class="recentes"><h2 class="sec">${t('ini.recentes')} <small>${t('ini.exemplo')}</small></h2><ul class="lista">${[1, 2, 3, 4].map((i) => `<li><span>${t('u.' + i)}</span><time>${t('tempo.min', { n: i * 3 })}</time></li>`).join('')}</ul></section>
      <section class="teste"><div><strong>${t('ini.teste', { dias: '{dias}' })}</strong></div><button class="btn btn-t" data-act="ir:plano">${t('ini.pro')}</button></section>
      <section class="notif" aria-label="${t('ini.notif')}"><h2 class="sec">${t('ini.notif')} <small>${t('ini.exemplo')}</small></h2><div class="notif-c"><span class="notif-i">${ic('bolt')}</span><div><b>${t('ini.notifT')}</b><br>${t('ini.notifD', { n })}</div></div></section>
      ${simular()}</main>`;
  }

  function comandos() {
    const q = S.busca.trim().toLowerCase();
    const lista = q ? todos().filter((c) => (t('c.' + c.k) + ' ' + c.aliases.join(' ') + ' ' + c.k).toLowerCase().includes(q)) : (PACOTES.find((p) => p.id === S.pacote)?.cmds || []).map((c) => ({ ...c, pk: S.pacote }));
    const pk = PACOTES.find((p) => p.id === S.pacote);
    const linhas = lista.map((c0) => { const c = cmd(c0.k); return `<li class="cmd"><button class="cmd-b" data-act="abrir:${c.k}"><span class="cmd-n"><b class="mono">${esc(S.prefixo + c.aliases[0])}</b>${c.admin ? `<em class="tag">${t('cmd.admins')}</em>` : ''}</span><span class="cmd-d">${t('c.' + c.k)}</span></button>${pk?.futuro && !q ? `<span class="tag">${t('cmd.futuro')}</span>` : sw(c.on, 'ligar:' + c.k, S.prefixo + c.aliases[0])}</li>`; }).join('');
    return `<main class="tela comandos"><label class="busca">${ic('search')}<input id="busca" type="search" placeholder="${t('cmd.busca')}" aria-label="${t('cmd.busca')}" value="${esc(S.busca)}"></label>
      ${q ? '' : `<div class="pacotes" role="tablist">${PACOTES.map((p) => `<button role="tab" aria-selected="${S.pacote === p.id}" class="chip ${S.pacote === p.id ? 'on' : ''}" data-act="pacote:${p.id}">${t('pk.' + p.id)}</button>`).join('')}</div>
      <p class="contagem">${t('cmd.ligadosN', { n: pk.cmds.filter((c) => c.on).length, m: pk.cmds.length })}</p>`}
      ${lista.length ? `<ul class="cmds">${linhas}</ul>` : `<div class="vazio">${seloForma('search', 'off', true)}<p>${t('cmd.vazio')}</p></div>`}</main>`;
  }

  function previa() {
    const ligadosDe = (id) => PACOTES.find((p) => p.id === id).cmds.filter((c) => c.on);
    const corpo = S.secoes.filter((s) => s.vis).map((s) => {
      const cs = ligadosDe(s.id);
      return cs.length ? `<div class="bs"><b>${esc(s.nome || '…')}</b>${cs.map((c) => `<div class="mono">${esc(S.prefixo + c.aliases[0])}</div>`).join('')}</div>` : '';
    }).join('');
    return `<div class="chat" aria-label="${t('menu.previa')}"><div class="bolha eu"><span class="mono">${esc(S.prefixo)}menu</span></div>
      <div class="bolha bot"><p>${esc(S.abertura)}</p>${corpo}<p class="rodape-b">${t('menu.chamar')}</p></div></div>`;
  }
  function menuTela() {
    return `<main class="tela menu"><section class="previa"><h2 class="sec">${t('menu.previa')}</h2><div id="prev">${previa()}</div></section>
      <section class="editor"><div class="ed-l"><span class="rot" id="rp">${t('menu.prefixo')}</span><div class="seg" role="radiogroup" aria-labelledby="rp">${['!', '.', '/'].map((p) => `<button role="radio" aria-checked="${S.prefixo === p}" class="${S.prefixo === p ? 'on' : ''}" data-act="prefixo:${p}"><span class="mono">${p}</span></button>`).join('')}</div></div>
      <label class="campo"><span>${t('menu.abertura')}</span><textarea id="abertura" rows="2">${esc(S.abertura)}</textarea></label>
      <h2 class="sec">${t('menu.secoes')}</h2><ul class="secs">${S.secoes.map((s, i) => `<li class="sec-i"><label class="campo campo-s"><span class="sr">${t('menu.secaoNome')}</span><input data-sec="${i}" value="${esc(s.nome)}" aria-label="${t('menu.secaoNome')}"></label>
        <button class="ib" data-act="subir:${i}" aria-label="${t('menu.subir')}" ${i === 0 ? 'disabled' : ''}>${ic('up')}</button><button class="ib" data-act="descer:${i}" aria-label="${t('menu.descer')}" ${i === S.secoes.length - 1 ? 'disabled' : ''}>${ic('down')}</button>${sw(s.vis, 'vis:' + i, t('menu.mostrar') + ': ' + s.nome)}</li>`).join('')}</ul></section></main>`;
  }

  function plano() {
    return `<main class="tela plano"><section class="cartao teste-c"><h2 class="sec">${t('pl.teste')}</h2><p class="gigante">${t('pl.restam', { dias: '{dias}' })}</p><div class="barra"><span style="width:40%"></span></div></section>
      <section class="cartao pro-c"><h2 class="sec">${t('pl.pro')}</h2><p class="gigante">${t('pl.preco')}</p><ul class="fatos">${[1, 2, 3].map((n) => `<li>${t('pl.r' + n)}</li>`).join('')}</ul>
        <h3>${t('pl.pagar')}</h3><p>${t('pl.pagarD')}</p><button class="btn btn-p" data-act="toast">${t('pl.assinar')}</button></section><p class="mini">${t('pl.nota')}</p></main>`;
  }

  /* ---------- folhas (bottom sheet) ---------- */
  function folha() {
    if (S.folha === 'bateria') return sheet(t('ini.bateriaT'), `<ol class="passos">${[1, 2, 3].map((n) => `<li><span class="n">${n}</span>${t('ini.bateriaS' + n)}</li>`).join('')}</ol><button class="btn btn-p" data-act="bateriaok">${t('ini.bateriaOk')}</button>`);
    if (S.aberto) {
      const c = cmd(S.aberto);
      const grupos = GRUPOS.map((g) => `<li class="linha-sw"><span>${t('g.' + g)}</span>${sw(c.grupos[g], 'grupo:' + g, t('g.' + g))}</li>`).join('');
      return sheet(`<span class="mono">${esc(S.prefixo + c.aliases[0])}</span>`, `<p>${t('c.' + c.k)}</p>
        <div class="linha-sw"><span>${t('cmd.ligado')}</span>${sw(c.on, 'ligar:' + c.k, t('cmd.ligado'))}</div>
        <div class="ed-l"><span class="rot" id="rq">${t('cmd.quem')}</span><div class="seg" role="radiogroup" aria-labelledby="rq"><button role="radio" aria-checked="${!c.admin}" class="${!c.admin ? 'on' : ''}" data-act="quem:todos">${t('cmd.todos')}</button><button role="radio" aria-checked="${c.admin}" class="${c.admin ? 'on' : ''}" data-act="quem:admin">${t('cmd.admins')}</button></div></div>
        <h3>${t('cmd.apelidos')}</h3><div class="chips">${c.aliases.map((a, i) => `<span class="chip ap"><span class="mono">${esc(S.prefixo + a)}</span>${c.aliases.length > 1 ? `<button class="ib mini-ib" data-act="tirar:${i}" aria-label="${t('cmd.remover')} ${esc(a)}">${ic('x')}</button>` : ''}</span>`).join('')}</div>
        <div class="linha"><label class="campo campo-s"><span class="sr">${t('cmd.novoApelido')}</span><input id="novoap" placeholder="${t('cmd.novoApelido')}" aria-label="${t('cmd.novoApelido')}" maxlength="16"></label><button class="btn btn-t" data-act="addap">${ic('plus')} ${t('cmd.add')}</button></div>
        <h3>${t('cmd.grupos')} <small>${t('ini.exemplo')}</small></h3><ul class="grupos-l">${grupos}</ul><button class="btn btn-p" data-act="fechar">${t('pronto')}</button>`);
    }
    return '';
  }
  const sheet = (titulo, corpo) => `<div class="veu" data-act="fechar"></div><div class="folha" role="dialog" aria-modal="true" aria-label="${titulo.replace(/<[^>]+>/g, '')}"><div class="alca"></div><div class="folha-h"><h2>${titulo}</h2><button class="ib" data-act="fechar" aria-label="${t('fechar')}">${ic('x')}</button></div><div class="folha-c">${corpo}</div></div>`;

  /* ---------- render ---------- */
  const TITULOS = { boas: 'app.nome', conectar: 'con.titulo', home: 'ini.titulo', comandos: 'cmd.titulo', menu: 'menu.titulo', plano: 'pl.titulo' };
  function render(foco) {
    const rolagem = $('.tela')?.scrollTop || 0, telaAntes = render.t; render.t = S.tela;
    aplicarTema();
    const tela = { boas, conectar, home: inicio, comandos, menu: menuTela, plano }[S.tela]();
    const comNav = ['home', 'comandos', 'menu', 'plano'].includes(S.tela);
    $('#app').innerHTML = `${S.tela === 'boas' ? '' : cabeca(t(TITULOS[S.tela]), S.tela === 'conectar' ? 'boas' : '')}${tela}${comNav ? nav() : ''}<div id="toast" class="toast" role="status" aria-live="polite"></div>${folha()}`;
    if (telaAntes === S.tela) { const el = $('.tela'); if (el) el.scrollTop = rolagem; }
    const f = $('.folha button, .folha input');
    if (S.folha || S.aberto) f?.focus();
    if (foco) { const el = $(foco); if (el) { el.focus(); if (el.setSelectionRange) el.setSelectionRange(el.value.length, el.value.length); } }
  }
  function toast(m) { const el = $('#toast'); if (!el) return; el.textContent = m; el.classList.add('v'); clearTimeout(toast.t); toast.t = setTimeout(() => el.classList.remove('v'), 1800); }

  /* ---------- eventos ---------- */
  const gerarCodigo = () => { const a = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; let s = ''; for (let i = 0; i < 8; i++) s += a[Math.floor(Math.random() * a.length)]; return s.slice(0, 4) + '-' + s.slice(4); };
  document.addEventListener('click', (ev) => {
    const el = ev.target.closest('[data-act]'); if (!el || el.disabled) return;
    const [a, ...r] = el.dataset.act.split(':'); const p = r.join(':');
    switch (a) {
      case 'ir': S.tela = p; S.folha = null; S.aberto = null; if (p === 'conectar' && S.estado === 'conectando') S.estado = 'desconectado'; render(); $('.tela')?.scrollTo?.(0, 0); break;
      case 'tema': S.escuro = !S.escuro; render(); break;
      case 'aba': S.aba = p; render(); break;
      case 'gerar': S.numero = ($('#num')?.value ?? S.numero); S.codigo = gerarCodigo(); S.passo = 2; render(); break;
      case 'copiar': navigator.clipboard?.writeText(S.codigo).catch(() => {}); toast(t('con.copiado')); break;
      case 'digitei': S.estado = 'conectando'; render(); setTimeout(() => { if (S.estado === 'conectando') { S.estado = 'conectado'; S.tela = 'home'; S.passo = 1; render(); } }, 1600); break;
      case 'estado': S.estado = p; if (S.tela === 'conectar' && p !== 'conectando') S.tela = 'conectar'; render(); break;
      case 'toast': toast(S.tela === 'plano' ? t('pl.breve') : t('toast.salvo')); break;
      case 'folha': S.folha = p; render(); break;
      case 'bateriaok': S.bateria = 'ok'; S.folha = null; render(); break;
      case 'fechar': S.folha = null; S.aberto = null; render(); break;
      case 'pacote': S.pacote = p; render(); break;
      case 'abrir': S.aberto = p; render(); break;
      case 'ligar': { const c = cmd(p); c.on = !c.on; render(); break; }
      case 'quem': cmd(S.aberto).admin = p === 'admin'; render(); break;
      case 'grupo': { const c = cmd(S.aberto); c.grupos[p] = !c.grupos[p]; render(); break; }
      case 'tirar': { const c = cmd(S.aberto); if (c.aliases.length > 1) c.aliases.splice(+p, 1); render(); break; }
      case 'addap': { const v = ($('#novoap').value || '').trim().toLowerCase().replace(/[^a-z0-9]/g, ''); const c = cmd(S.aberto); if (v && !c.aliases.includes(v)) c.aliases.push(v); render('#novoap'); break; }
      case 'prefixo': S.prefixo = p; render(); break;
      case 'subir': case 'descer': { const i = +p, j = a === 'subir' ? i - 1 : i + 1; [S.secoes[i], S.secoes[j]] = [S.secoes[j], S.secoes[i]]; render(); break; }
      case 'vis': S.secoes[+p].vis = !S.secoes[+p].vis; render(); break;
    }
  });
  document.addEventListener('change', (ev) => { if (ev.target.dataset.actChange === 'ciente') { S.ciente = ev.target.checked; render(); $('.marca input')?.focus(); } });
  document.addEventListener('input', (ev) => {
    const el = ev.target;
    if (el.id === 'busca') { S.busca = el.value; render('#busca'); }
    else if (el.id === 'abertura') { S.abertura = el.value; $('#prev').innerHTML = previa(); }
    else if (el.dataset.sec !== undefined) { S.secoes[+el.dataset.sec].nome = el.value; $('#prev').innerHTML = previa(); }
    else if (el.id === 'num') S.numero = el.value;
  });
  document.addEventListener('keydown', (ev) => { if (ev.key === 'Escape' && (S.folha || S.aberto)) { S.folha = null; S.aberto = null; render(); } });

  render();
})();
