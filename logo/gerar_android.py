#!/usr/bin/env python3
"""Gera os vetores do ícone do app (variação A, bot-figurinha) a partir da mesma geometria do SVG.
Uso (na pasta do projeto): python3 logo/gerar_android.py"""
import os
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
# Geometria em 512 (a mesma de gerar_mistura.py, variação A)
CORPO = "M180 140 H332 A80 80 0 0 1 412 220 V336 L320 428 H180 A80 80 0 0 1 100 348 V220 A80 80 0 0 1 180 140 Z"
ABA = "M412 336 L330 336 Q320 336 320 346 L320 428 Z"
def circulo(cx, cy, r): return f"M{cx-r},{cy} a{r},{r} 0 1,0 {2*r},0 a{r},{r} 0 1,0 {-2*r},0 Z"
OLHOS = circulo(198, 268, 28) + " " + circulo(314, 268, 28)
HASTE = "M256 140 V96"
BOLA = circulo(256, 78, 27)
BBOX_CX, BBOX_CY = 256, 239.5   # centro do desenho (antena até a base)

def vetor(larg, vp, escala, partes, nome):
    tx = vp / 2 - BBOX_CX * escala; ty = vp / 2 - BBOX_CY * escala
    corpo = "\n".join(partes)
    xml = (f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{larg}dp" android:height="{larg}dp" android:viewportWidth="{vp}" android:viewportHeight="{vp}">\n'
           f'    <group android:scaleX="{escala:.4f}" android:scaleY="{escala:.4f}" android:translateX="{tx:.2f}" android:translateY="{ty:.2f}">\n{corpo}\n    </group>\n</vector>\n')
    open(os.path.join(RES, "drawable", nome), "w").write(xml)

branco, cobalto, aba = "#FFFFFF", "#2745C9", "#9EABE7"
# Ícone adaptativo: 108 dp. Os lançadores mostram só o miolo (cerca de 72 dp), então o desenho tem 44 dp de altura, com folga em volta.
vetor(108, 108, 44 / 377, [
    f'        <path android:fillColor="{branco}" android:pathData="{CORPO}"/>',
    f'        <path android:fillColor="{aba}" android:pathData="{ABA}"/>',
    f'        <path android:fillColor="{cobalto}" android:pathData="{OLHOS}"/>',
    f'        <path android:strokeColor="{branco}" android:strokeWidth="22" android:strokeLineCap="round" android:pathData="{HASTE}"/>',
    f'        <path android:fillColor="{branco}" android:pathData="{BOLA}"/>'], "ic_primeiro_plano.xml")
# Ícone temático (Android 13+): uma cor só; olhos viram furos e a aba fica mais clara.
# A aba é furada no corpo e redesenhada com 45% de opacidade: sem isso ela some, por ter a mesma cor do corpo.
mono = [f'        <path android:fillColor="#000000" android:fillType="evenOdd" android:pathData="{CORPO} {ABA} {OLHOS}"/>',
        f'        <path android:fillColor="#000000" android:fillAlpha="0.45" android:pathData="{ABA}"/>',
        f'        <path android:strokeColor="#000000" android:strokeWidth="22" android:strokeLineCap="round" android:pathData="{HASTE}"/>',
        f'        <path android:fillColor="#000000" android:pathData="{BOLA}"/>']
vetor(108, 108, 44 / 377, mono, "ic_monocromatico.xml")
# Marca dentro do app (barra de cima): viewport justo em volta do desenho (312 x 377), uma cor só, olhos furados.
def marca():
    corpo = "\n".join(mono)
    xml = ('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="20dp" android:height="24dp" android:viewportWidth="312" android:viewportHeight="377">\n'
           f'    <group android:translateX="-100" android:translateY="-51">\n{corpo}\n    </group>\n</vector>\n')
    open(os.path.join(RES, "drawable", "ic_marca.xml"), "w").write(xml)
marca()
# Notificação (barra de status, 24 dp, só silhueta branca).
vetor(24, 24, 20 / 377, [p.replace("#000000", "#FFFFFF").replace(f"{CORPO} {ABA} {OLHOS}", f"{CORPO} {OLHOS}").replace(' android:fillAlpha="0.45"', "") for p in mono], "ic_notificacao.xml")
open(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"), "w").write(
    '<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
    '    <background android:drawable="@color/icone_fundo" />\n    <foreground android:drawable="@drawable/ic_primeiro_plano" />\n'
    '    <monochrome android:drawable="@drawable/ic_monocromatico" />\n</adaptive-icon>\n')
print("ok")
