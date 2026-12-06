#!/bin/sh
# Baixa o libnode (Node 24.5 para Android) e instala o Baileys. Rode uma vez antes do build.
set -e
cd "$(dirname "$0")"
TAG=v24.5.0-capawesome.1
SHA=1aba9dc5f9df5aed0b4fbfdb9b23252b4b5642fbc6df0e53a777669bbb5cc3b5
tmp=$(mktemp -d)
gh release download "$TAG" -R capawesome-team/nodejs-mobile -p '*android.zip' -D "$tmp"
echo "$SHA  $(ls "$tmp"/*.zip)" | sha256sum -c -
mkdir -p libnode && unzip -qo "$tmp"/*.zip -d libnode && rm -rf libnode/bin/armeabi-v7a "$tmp"
cd app/src/main/assets/nodeapp
npm install --omit=dev --ignore-scripts --omit=optional
rm -rf node_modules/@img node_modules/.package-lock.json
# O app usa os mesmos arquivos (evita duplicar 400 MB).
cd ../../../../..
ln -sfn ../spike/libnode engine/libnode
ln -sfn ../../../spike/app/src/main/assets/nodeapp/node_modules engine/assets/nodeapp/node_modules
