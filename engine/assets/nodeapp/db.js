// Dados dos comandos (XP, moedas, aniversários, lembretes, termo) em work/dados.json. Gravação com atraso e troca atômica.
const fs = require('fs');
module.exports = (arq) => {
  const d = { g: {}, lemb: [], termo: { dia: '', jog: {} } };
  try { Object.assign(d, JSON.parse(fs.readFileSync(arq, 'utf8'))); } catch {}
  let t = null;
  const salvar = () => {
    if (t) return;
    t = setTimeout(() => { t = null; try { fs.writeFileSync(arq + '.tmp', JSON.stringify(d)); fs.renameSync(arq + '.tmp', arq); } catch {} }, 2000);
  };
  const agora = () => { if (t) { clearTimeout(t); t = null; } try { fs.writeFileSync(arq + '.tmp', JSON.stringify(d)); fs.renameSync(arq + '.tmp', arq); } catch {} };
  const g = (jid) => (d.g[jid] ??= { xp: {}, eco: {}, nivers: [], avisou: '' });
  return { d, g, salvar, agora };
};
