// Figurinha com áudio (formato do WhatsApp de nov/2026, capturado de uma figurinha real e já usado no zapbot):
//   Message.134 { 1: Message { stickerMessage(26) { ...campos normais..., 26: AudioMessage-like (upload e chave próprios) } } }
// Os campos 134 e 26 não existem no proto do Baileys, então são escritos à mão no encode de Message.
const FIELD_WRAPPER = 134, FIELD_STICKER_AUDIO = 26;

const varint = (n) => { const o = []; let v = n; while (v > 0x7f) { o.push((v & 0x7f) | 0x80); v = Math.floor(v / 128); } o.push(v); return o; };
const lenField = (num, payload) => Buffer.concat([Buffer.from(varint(num * 8 + 2)), Buffer.from(varint(payload.length)), payload]);

let remendado = false;
function remendar(proto) {
  if (remendado) return; remendado = true;
  const original = proto.Message.encode.bind(proto.Message);
  proto.Message.encode = (m, w) => {
    const writer = original(m, w);
    if (m.__stickerAudioRaw) writer.uint32(FIELD_WRAPPER * 8 + 2).bytes(m.__stickerAudioRaw);
    return writer;
  };
}

function conteudo(proto, sticker, audio) {
  const audioBytes = proto.Message.AudioMessage.encode(audio).finish();
  const stickerBytes = Buffer.concat([proto.Message.StickerMessage.encode(sticker).finish(), lenField(FIELD_STICKER_AUDIO, audioBytes)]);
  return lenField(1, lenField(26, stickerBytes));
}

/** Envia a figurinha animada com o áudio embutido. webp = WebP animado 512x512, ogg = Opus em Ogg. */
async function enviarFigurinhaComAudio(B, sock, jid, webp, ogg, segundos) {
  remendar(B.proto);
  const up = { upload: sock.waUploadToServer };
  // os dois envios para o servidor andam juntos (antes um esperava o outro terminar)
  const [fig, aud] = await Promise.all([
    B.prepareWAMessageMedia({ sticker: Buffer.from(webp) }, up),
    B.prepareWAMessageMedia({ audio: Buffer.from(ogg), mimetype: 'audio/ogg; codecs=opus', seconds: segundos }, up),
  ]);
  const sticker = fig.stickerMessage, audio = aud.audioMessage;
  if (!sticker || !audio) throw new Error('upload de mídia não retornou sticker/áudio');
  audio.ptt = null; audio.waveform = null; sticker.isAnimated = true; // o original capturado não marca ptt nem waveform
  const messageId = B.generateMessageID();
  await sock.relayMessage(jid, { __stickerAudioRaw: conteudo(B.proto, sticker, audio) }, { messageId });
  return messageId;
}

module.exports = { enviarFigurinhaComAudio, conteudo };
