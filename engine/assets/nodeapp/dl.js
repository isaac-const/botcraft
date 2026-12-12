// !dl: baixa o vídeo de um link (YouTube, TikTok, X, Reddit, Instagram). Tudo em Node puro, sem yt-dlp (não roda no Android).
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
  const PASSO = 4 * 1024 * 1024, n = Math.ceil(tamanho / PASSO), partes = new Array(n); let prox = 0, falhou = false;
  // 4 pedaços ao mesmo tempo: em vez de esperar um por vez, a banda do celular é usada inteira
  await Promise.all(Array.from({ length: Math.min(4, n) }, async () => {
    while (prox < n && !falhou) {
      const i = prox++, ini = i * PASSO;
      try { const r = await pegar(url, { headers: { Range: `bytes=${ini}-${Math.min(tamanho - 1, ini + PASSO - 1)}` } }); partes[i] = Buffer.from(await r.arrayBuffer()); }
      catch (e) { falhou = true; throw e; }
    }
  }));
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


// ---------- Reddit: token anônimo do app (sem login) + API oauth. Vídeo e áudio vêm separados e precisam ser juntados. ----------
const UA_REDDIT = 'Reddit/Version 2024.20.0/Build 1/Android 13';
let tokenReddit = null;
async function redditToken() {
  if (tokenReddit && tokenReddit.ate > Date.now()) return tokenReddit.t;
  const dev = require('crypto').randomUUID();
  const r = await pegar('https://www.reddit.com/api/v1/access_token', {
    method: 'POST',
    headers: { 'User-Agent': UA_REDDIT, Authorization: 'Basic ' + Buffer.from('ohXpoqrZYub1kg:').toString('base64'), 'Content-Type': 'application/x-www-form-urlencoded' },
    body: 'grant_type=' + encodeURIComponent('https://oauth.reddit.com/grants/installed_client') + '&device_id=' + dev,
  });
  const j = await r.json();
  if (!j.access_token) throw new Error('sem token do reddit');
  tokenReddit = { t: j.access_token, ate: Date.now() + (Number(j.expires_in) || 3600) * 1000 - 60000 };
  return tokenReddit.t;
}
async function redditApi(caminho) {
  const r = await pegar('https://oauth.reddit.com' + caminho, { headers: { 'User-Agent': UA_REDDIT, Authorization: 'Bearer ' + await redditToken() } }, 2);
  return r.json();
}

async function reddit(url, log, muxar) {
  const u = new URL(url); const d = dominio(url);
  let id = null;
  let m = /\/comments\/([a-z0-9]+)/i.exec(u.pathname);
  if (m) id = m[1];
  else if (d === 'redd.it') { m = /^\/([a-z0-9]+)/i.exec(u.pathname); if (m) id = m[1]; }
  else if (/^\/r\/[^/]+\/s\/[\w]+/i.test(u.pathname)) { // link de compartilhar: o Reddit responde com um redirecionamento para o post
    const r = await fetch('https://oauth.reddit.com' + u.pathname, { redirect: 'manual', headers: { 'User-Agent': UA_REDDIT, Authorization: 'Bearer ' + await redditToken() }, signal: AbortSignal.timeout(30000) });
    m = /\/comments\/([a-z0-9]+)/i.exec(r.headers.get('location') || ''); if (m) id = m[1];
  }
  if (!id) throw new Aviso('dlRdNao');
  const j = await redditApi('/by_id/t3_' + id + '?raw_json=1');
  let post = j && j.data && j.data.children && j.data.children[0] && j.data.children[0].data;
  if (!post) throw new Aviso('dlRdNao');
  if (post.crosspost_parent_list && post.crosspost_parent_list[0]) post = post.crosspost_parent_list[0];
  const rv = (post.media && post.media.reddit_video) || (post.secure_media && post.secure_media.reddit_video)
    || (post.preview && post.preview.reddit_video_preview);
  const titulo = (post.title || 'reddit').slice(0, 200);
  if (!rv || !rv.fallback_url) {
    const gif = post.preview && post.preview.images && post.preview.images[0] && post.preview.images[0].variants && post.preview.images[0].variants.mp4;
    if (gif && gif.source && gif.source.url) return { buffer: await baixarArquivo(gif.source.url, 0), titulo, nome: `reddit-${id}.mp4` };
    throw new Aviso('dlRdSem');
  }
  const base = rv.fallback_url.split('?')[0].replace(/\/[^/]+$/, '');
  // vídeo e áudio vêm em arquivos separados: baixa os dois ao mesmo tempo
  const baixaAudio = async () => {
    if (rv.has_audio === false) return null;
    for (const nome of ['CMAF_AUDIO_128.mp4', 'CMAF_AUDIO_64.mp4', 'DASH_AUDIO_128.mp4', 'DASH_audio.mp4']) {
      try { return await baixarArquivo(`${base}/${nome}`, 0); } catch {}
    }
    return null;
  };
  const [video, audio] = await Promise.all([baixarArquivo(rv.fallback_url.split('?')[0], 0), baixaAudio()]);
  log(`dl reddit ${id}: vídeo ${video.length} B, áudio ${audio ? audio.length + ' B' : 'nenhum'}`);
  if (!audio) return { buffer: video, titulo, nome: `reddit-${id}.mp4` };
  let junto = null;
  try { junto = muxar ? await muxar(video, audio) : null; } catch (e) { log('mux falhou: ' + (e && e.message)); }
  return { buffer: junto || video, titulo, nome: `reddit-${id}.mp4` }; // se não deu para juntar, manda só o vídeo (sem som)
}

// ---------- Instagram: a página de incorporação (embed) de posts públicos traz o link do vídeo ----------
const UA_IG = 'Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1'; // com UA de Android a página vem sem o vídeo
async function instagram(url) {
  const m = /instagram\.com\/(?:[^/]+\/)?(?:reels?|p|tv)\/([\w-]+)/i.exec(url);
  if (!m) throw new Aviso('dlIgNao');
  const r = await pegar(`https://www.instagram.com/reel/${m[1]}/embed/captioned/`, { headers: { 'User-Agent': UA_IG, 'Accept-Language': 'en-US,en;q=0.9' } }, 2);
  const html = await r.text();
  const v = /video_url\\?":\\?"(.*?)\\?"/.exec(html);
  if (!v) throw new Aviso(/EmbeddedMediaImage/.test(html) ? 'dlIgFoto' : 'dlIgPriv');
  const link = v[1].replace(/\\\\\\\//g, '/').replace(/\\\//g, '/').replace(/\\\\u0026/g, '&').replace(/\\u0026/g, '&').replace(/\\+$/, '');
  let titulo = 'instagram';
  const t = /class="Caption"[^>]*>[\s\S]*?<\/a>([\s\S]*?)<div class="CaptionComments"/.exec(html);
  if (t) titulo = t[1].replace(/<[^>]+>/g, ' ').replace(/&#(\d+);/g, (_, n) => String.fromCharCode(n)).replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim().slice(0, 200) || titulo;
  return { buffer: await baixarArquivo(link, 0), titulo, nome: `instagram-${m[1]}.mp4` };
}

/** url -> { buffer, titulo, nome }. Lança Aviso com texto pronto quando não dá. */
async function baixarLink(url, log = () => {}, muxar = null) {
  const d = dominio(url);
  if (/(^|\.)(youtube\.com|youtu\.be)$/.test(d)) return youtube(url, log);
  if (/(^|\.)tiktok\.com$/.test(d)) return tiktok(url);
  if (/(^|\.)(x\.com|twitter\.com|fxtwitter\.com|vxtwitter\.com)$/.test(d)) return xtweet(url.replace(/fxtwitter|vxtwitter/, 'x'));
  if (/(^|\.)(reddit\.com|redd\.it)$/.test(d)) return reddit(url, log, muxar);
  if (/(^|\.)instagram\.com$/.test(d)) return instagram(url);
  throw new Aviso('dlSite2');
}

module.exports = { baixarLink, achaLink, Aviso };
