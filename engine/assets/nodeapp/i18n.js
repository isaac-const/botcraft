// Textos do bot por idioma (gerados por tools/gerar-textos.cjs em idiomas.json). Idioma que falta cai no inglês.
const D = require('./idiomas.json');
const PADRAO = 'en';
const lang = (l) => (D[l] ? l : PADRAO);
// T('pt', 'figUso', { c: '!s' }) -> texto com {c} trocado. Chave que não existe volta como está.
function T(l, k, v = {}) {
  const t = D[lang(l)]['bot.' + k] ?? D[PADRAO]['bot.' + k] ?? k;
  return t.replace(/\{(\w+)\}/g, (m, n) => (v[n] !== undefined ? v[n] : m));
}
// Apelidos de um comando em TODOS os idiomas (o bot atende !sorteio e !raffle ao mesmo tempo).
function apelidos(k) {
  const s = new Set();
  for (const l of Object.keys(D)) for (const a of (D[l]['an.' + k] || '').split(',')) if (a.trim()) s.add(a.trim().toLowerCase());
  return [...s];
}
// Primeiro apelido do comando no idioma (para citar no texto: "Use !diaria").
const nome = (l, k) => ((D[lang(l)]['an.' + k] || D[PADRAO]['an.' + k] || k).split(',')[0]).trim();
// Palavra que significa "tudo" em qualquer idioma (aposta).
const TUDO = () => [...Object.values(D).map((x) => (x['bot.tudo'] || '').toLowerCase()).filter(Boolean), 'всё', 'todos', 'tous'];
module.exports = { T, apelidos, nome, TUDO, lang };
