// !dl: baixa o vídeo de um link (YouTube, TikTok, X). Tudo em Node puro, sem yt-dlp (não roda no Android).
// YouTube: youtubei.js (cliente Android, MP4 com som). TikTok: API pública do tikwm. X: API pública do fxtwitter.
const LIMITE = 90 * 1024 * 1024; // acima disso não cabe com folga na memória do celular nem no WhatsApp
const UA = 'Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36';

class Aviso extends Error {} // mensagem pronta para mostrar ao usuário

const achaLink = (t) => { const m = /https?:\/\/[^\s<>"']+/i.exec(t || ''); return m ? m[0].replace(/[).,;!?]+$/, '') : null; };
const dominio = (u) => { try { return new URL(u).hostname.replace(/^(www\.|m\.|mobile\.)/, ''); } catch { return ''; } };

async function pegar(url, opc = {}, tentativas = 3) {
  let ultimo;
  for (let i = 0; i < tentativas; i++) {
    try {
      const r = await fetch(url, { ...opc, headers: { 'User-Agent': UA, ...(opc.headers || {}) }, signal: AbortSignal.timeout(60000) });
      if (!r.ok) throw new Error('HTTP ' + r.status);
      return r;
    } catch (e) { ultimo = e; await new Promise((ok) => setTimeout(ok, 800 * (i + 1))); }
  }
  throw ultimo;
}

/** Baixa o arquivo em pedaços (a Google limita a velocidade do pedido inteiro) e confere o tamanho. */
async function baixarArquivo(url, tamanho) {
  if (tamanho && tamanho > LIMITE) throw new Aviso('dlGrande');
  if (!tamanho) { const r = await pegar(url); const b = Buffer.from(await r.arrayBuffer()); if (b.length > LIMITE) throw new Aviso('dlGrande'); return b; }
  const partes = []; const PASSO = 4 * 1024 * 1024;
  for (let i = 0; i < tamanho; i += PASSO) {
    const r = await pegar(url, { headers: { Range: `bytes=${i}-${Math.min(tamanho - 1, i + PASSO - 1)}` } });
    partes.push(Buffer.from(await r.arrayBuffer()));
  }
  return Buffer.concat(partes);
}

let yt = null;
async function youtube(url, log) {
  const { Innertube, UniversalCache, Platform } = await import('youtubei.js');
  Platform.shim.eval = async (data, env) => {
    const props = []; if (env.n) props.push(`n: exportedVars.nFunction("${env.n}")`); if (env.sig) props.push(`sig: exportedVars.sigFunction("${env.sig}")`);
    return new Function(`${data.output}\nreturn { ${props.join(', ')} }`)();
  };
  const u = new URL(url); let id = u.searchParams.get('v');
  if (!id) { const m = /(?:youtu\.be\/|\/shorts\/|\/live\/|\/embed\/)([\w-]{11})/.exec(url); id = m && m[1]; }
  if (!id) throw new Aviso('dlYtNao');
  yt = yt || await Innertube.create({ cache: new UniversalCache(false), generate_session_locally: true });
  const info = await yt.getBasicInfo(id, { client: 'ANDROID' });
  const st = info.playability_status?.status;
  if (st && st !== 'OK') throw new Aviso('dlYtPriv');
  const f = (info.streaming_data?.formats || []).filter((x) => x.mime_type?.includes('mp4') && x.mime_type.includes('mp4a')).sort((a, b) => (b.height || 0) - (a.height || 0))[0];
  if (!f) throw new Aviso('dlYtFmt');
  const dur = Number(info.basic_info?.duration || 0);
  if (dur > 20 * 60) throw new Aviso('dlYtLongo');
  const link = f.url || await f.decipher(yt.session.player);
  log(`dl youtube ${id}: ${f.quality_label || f.height + 'p'}, ${f.content_length || '?'} B`);
  const tam = Number(f.content_length) || Number(new URL(link).searchParams.get('clen')) || 0;
  return { buffer: await baixarArquivo(link, tam), titulo: info.basic_info?.title || 'video', nome: `${id}.mp4` };
}

async function tiktok(url) {
  const j = await (await pegar('https://www.tikwm.com/api/?hd=0&url=' + encodeURIComponent(url))).json();
  const d = j && j.data;
  if (!d || j.code !== 0) throw new Aviso('dlTkPriv');
  if (!d.play && !d.hdplay) throw new Aviso(d.images ? 'dlTkFotos' : 'dlTkNao');
  const link = d.play || d.hdplay; // `play` costuma ser H.264 (toca em qualquer celular); `hdplay` às vezes vem em HEVC
  return { buffer: await baixarArquivo(link, 0), titulo: d.title || 'tiktok', nome: `tiktok-${d.id}.mp4` };
}

async function xtweet(url) {
  const m = /(?:x|twitter)\.com\/([^/?#]+)\/status\/(\d+)/i.exec(url);
  if (!m) throw new Aviso('dlXNao');
  const j = await (await pegar(`https://api.fxtwitter.com/${m[1]}/status/${m[2]}`)).json();
  const v = j && j.tweet && j.tweet.media && j.tweet.media.videos && j.tweet.media.videos[0];
  if (!v || !v.url) throw new Aviso('dlXSem');
  return { buffer: await baixarArquivo(v.url, 0), titulo: (j.tweet.text || 'video').slice(0, 80), nome: `x-${m[2]}.mp4` };
}

/** url -> { buffer, titulo, nome }. Lança Aviso com texto pronto quando não dá. */
async function baixarLink(url, log = () => {}) {
  const d = dominio(url);
  if (/(^|\.)(youtube\.com|youtu\.be)$/.test(d)) return youtube(url, log);
  if (/(^|\.)tiktok\.com$/.test(d)) return tiktok(url);
  if (/(^|\.)(x\.com|twitter\.com|fxtwitter\.com|vxtwitter\.com)$/.test(d)) return xtweet(url.replace(/fxtwitter|vxtwitter/, 'x'));
  if (/(^|\.)(instagram\.com|reddit\.com|redd\.it)$/.test(d)) throw new Aviso('dlSite1');
  throw new Aviso('dlSite2');
}

module.exports = { baixarLink, achaLink, Aviso };
