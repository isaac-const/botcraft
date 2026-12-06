// Gera app/src/main/res/values/strings.xml a partir dos textos do protótipo (mesmas chaves).
const fs = require('fs'), vm = require('vm');
const ctx = { Object }; vm.createContext(ctx);
for (const f of ['prototipo/shared/dados.js', 'prototipo/d/textos.js']) vm.runInContext(fs.readFileSync(f, 'utf8').replace(/^const /gm, 'var '), ctx);
const esc = (s) => s.replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '\\"').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/@/g, '\\@').replace(/\?/g, '\\?');
if (fs.existsSync('tools/textos-app.json')) Object.assign(ctx.PT, JSON.parse(fs.readFileSync('tools/textos-app.json', 'utf8')));
let out = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Gerado por tools/gerar-textos.cjs. Não edite à mão. -->\n<resources>\n';
for (const [k, v] of Object.entries(ctx.PT)) {
  const nomes = []; let i = 0;
  const s = esc(v).replace(/\{([^}]+)\}/g, (_, n) => { if (!nomes.includes(n)) nomes.push(n); return `%${nomes.indexOf(n) + 1}$s`; });
  out += `    <string name="${k.replace(/\./g, '_')}">${s}</string>\n`;
}
fs.writeFileSync('app/src/main/res/values/strings.xml', out + '</resources>\n');
console.log(Object.keys(ctx.PT).length, 'textos');
