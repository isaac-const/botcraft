// Põe no WebP da figurinha o nome do pacote e o autor (EXIF do WhatsApp), que aparecem ao abrir a figurinha.
const PACOTE = { 'sticker-pack-id': 'studio.botcraft', 'sticker-pack-name': 'BotCraft', 'sticker-pack-publisher': 'github.com/isaac-const/botcraft', 'android-app-store-link': '', 'ios-app-store-link': '' };

const u32 = (n) => { const b = Buffer.alloc(4); b.writeUInt32LE(n); return b; };
const chunk = (tipo, dados) => Buffer.concat([Buffer.from(tipo, 'ascii'), u32(dados.length), dados, dados.length % 2 ? Buffer.alloc(1) : Buffer.alloc(0)]);

function exifDoPacote() {
  const json = Buffer.from(JSON.stringify(PACOTE), 'utf8');
  const cab = Buffer.from([0x49, 0x49, 0x2a, 0, 0x08, 0, 0, 0, 0x01, 0, 0x41, 0x57, 0x07, 0, 0, 0, 0, 0, 0x16, 0, 0, 0]);
  cab.writeUInt32LE(json.length, 14);
  return Buffer.concat([cab, json]);
}

/** Devolve o WebP com o chunk EXIF. Se algo estranho, devolve o original (a figurinha sai sem pacote, mas sai). */
function comPacote(webp) {
  try {
    if (webp.length < 20 || webp.toString('ascii', 0, 4) !== 'RIFF' || webp.toString('ascii', 8, 12) !== 'WEBP') return webp;
    let corpo = webp.subarray(12);
    if (corpo.toString('ascii', 0, 4) === 'VP8X') {
      const vp8x = Buffer.from(corpo.subarray(8, 18)); vp8x[0] |= 0x08; // flag EXIF
      const tam = 8 + 10 + (10 % 2);
      corpo = Buffer.concat([chunk('VP8X', vp8x), corpo.subarray(tam)]);
    } else {
      // WebP simples: vira estendido (VP8X) com o tamanho lido do quadro
      const t = corpo.toString('ascii', 0, 4); let w, h, alfa = 0;
      if (t === 'VP8 ') { w = corpo.readUInt16LE(14) & 0x3fff; h = corpo.readUInt16LE(16) & 0x3fff; }
      else if (t === 'VP8L') { const v = corpo.readUInt32LE(9); w = (v & 0x3fff) + 1; h = ((v >> 14) & 0x3fff) + 1; alfa = 0x10; }
      else return webp;
      const x = Buffer.alloc(10); x[0] = 0x08 | alfa; x.writeUIntLE(w - 1, 4, 3); x.writeUIntLE(h - 1, 7, 3);
      corpo = Buffer.concat([chunk('VP8X', x), corpo]);
    }
    const tudo = Buffer.concat([Buffer.from('WEBP'), corpo, chunk('EXIF', exifDoPacote())]);
    return Buffer.concat([Buffer.from('RIFF'), u32(tudo.length), tudo]);
  } catch { return webp; }
}
module.exports = { comPacote, PACOTE };
