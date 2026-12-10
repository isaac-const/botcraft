// Gera os textos do app e do bot a partir de tools/i18n/<idioma>.json (pt é a fonte; en é o padrão do Android).
//  - app/src/main/res/values/strings.xml (en) e values-<idioma>/strings.xml
//  - app/src/main/res/xml/locales_config.xml (idiomas que o Android 13+ mostra nos ajustes do sistema)
//  - engine/assets/nodeapp/idiomas.json (chaves bot.* e an.* de cada idioma, lidas pelo motor)
const fs = require('fs'), path = require('path');
const dir = 'tools/i18n', res = 'app/src/main/res';
const langs = fs.readdirSync(dir).filter((f) => f.endsWith('.json')).map((f) => f.slice(0, -5)).sort();
const L = Object.fromEntries(langs.map((l) => [l, JSON.parse(fs.readFileSync(path.join(dir, l + '.json'), 'utf8'))]));
const esc = (s) => s.replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '\\"').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/@/g, '\\@').replace(/\?/g, '\\?').replace(/\n/g, '\\n');
const nomesDe = (s) => { const n = []; s.replace(/\{([^}]+)\}/g, (_, x) => { if (!n.includes(x)) n.push(x); }); return n; };
const erros = [];
for (const l of langs) {
  let out = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Gerado por tools/gerar-textos.cjs. Não edite à mão. -->\n<resources>\n';
  for (const [k, v] of Object.entries(L[l])) {
    if (k.startsWith('bot.')) continue;
    const base = nomesDe(L.pt[k] || ''), usados = nomesDe(v);
    if (l !== 'pt' && L.pt[k] === undefined) erros.push(`${l}: chave ${k} não existe em pt`);
    for (const u of usados) if (L.pt[k] !== undefined && !base.includes(u)) erros.push(`${l}: ${k} usa {${u}}`);
    const s = esc(v).replace(/\{([^}]+)\}/g, (_, n) => `%${(base.includes(n) ? base : usados).indexOf(n) + 1}$s`);
    out += `    <string name="${k.replace(/\./g, '_')}">${s}</string>\n`;
  }
  const pasta = path.join(res, l === 'en' ? 'values' : 'values-' + (l === 'id' ? 'in' : l)); // o Android ainda usa "in" para indonésio
  fs.mkdirSync(pasta, { recursive: true }); fs.writeFileSync(path.join(pasta, 'strings.xml'), out + '</resources>\n');
}
for (const k of Object.keys(L.pt)) if (!k.startsWith('bot.') && L.en && L.en[k] === undefined) erros.push(`en: falta ${k}`);
const bot = {}; for (const l of langs) bot[l] = Object.fromEntries(Object.entries(L[l]).filter(([k]) => k.startsWith('bot.') || k.startsWith('an.')));
fs.writeFileSync('engine/assets/nodeapp/idiomas.json', JSON.stringify(bot));
fs.mkdirSync(path.join(res, 'xml'), { recursive: true });
fs.writeFileSync(path.join(res, 'xml/locales_config.xml'), '<?xml version="1.0" encoding="utf-8"?>\n<locale-config xmlns:android="http://schemas.android.com/apk/res/android">\n' + langs.map((l) => `    <locale android:name="${l}" />\n`).join('') + '</locale-config>\n');
const sem = (o) => Object.keys(o).filter((k) => !k.startsWith('an.'));
for (const l of langs) { const f = sem(L[l]).length; if (f < sem(L.pt).length) erros.push(`${l}: faltam ${sem(L.pt).filter((k) => L[l][k] === undefined).join(' ')}`); }
console.log(langs.join(' '), '|', Object.keys(L.pt).length, 'chaves');
if (erros.length) { console.log(erros.slice(0, 40).join('\n')); process.exitCode = 1; }
