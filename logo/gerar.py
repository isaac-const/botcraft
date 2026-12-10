#!/usr/bin/env python3
"""Gera as 5 alternativas de logo do BotCraft (SVG) e a folha de comparação. Uso: python3 logo/gerar.py"""
import os, subprocess
AQUI = os.path.dirname(os.path.abspath(__file__))
COBALTO, CLARO, ESCURO, FUNDO_ESC = "#2745C9", "#DDE3FF", "#0B1A66", "#101216"
RAIO = "M13,3L5,13h6l-1,8 8,-10h-6z"  # o raio do ícone atual (grade 24)

def raio(cx, cy, s, cor):
    return f'<path d="{RAIO}" fill="{cor}" transform="translate({cx-11.5*s:.1f} {cy-12*s:.1f}) scale({s})"/>'

def m1(f, c):  # balão com raio vazado
    return (f'<rect x="92" y="108" width="328" height="252" rx="88" fill="{f}"/>'
            f'<path d="M150 340 L118 430 L250 352 Z" fill="{f}" stroke="{f}" stroke-width="14" stroke-linejoin="round"/>' + raio(256, 236, 9.5, c))

def m2(f, c):  # balão com olhos e antena: o bot
    return (f'<rect x="92" y="138" width="328" height="238" rx="88" fill="{f}"/>'
            f'<path d="M150 356 L118 438 L250 366 Z" fill="{f}" stroke="{f}" stroke-width="14" stroke-linejoin="round"/>'
            f'<circle cx="204" cy="256" r="25" fill="{c}"/><circle cx="308" cy="256" r="25" fill="{c}"/>'
            f'<path d="M256 138 V92" stroke="{f}" stroke-width="22" stroke-linecap="round"/><circle cx="256" cy="76" r="26" fill="{f}"/>')

def m3(f, c):  # B feito de dois balões empilhados (traço)
    return (f'<path d="M180 120 V392 M180 120 H268 C338 120 338 250 268 250 H180 M268 250 C352 250 352 392 268 392 H180" '
            f'fill="none" stroke="{f}" stroke-width="64" stroke-linecap="round" stroke-linejoin="round"/>')

def mistura(a, b, t):
    ca = [int(a[k:k+2], 16) for k in (1, 3, 5)]; cb = [int(b[k:k+2], 16) for k in (1, 3, 5)]
    return "#" + "".join(f"{round(x*(1-t)+y*t):02X}" for x, y in zip(ca, cb))

def m4(f, c):  # figurinha com canto dobrado e raio
    aba = mistura(f, c, .45)
    return (f'<path d="M180 100 H332 A80 80 0 0 1 412 180 V296 L296 412 H180 A80 80 0 0 1 100 332 V180 A80 80 0 0 1 180 100 Z" fill="{f}"/>'
            f'<path d="M412 296 L296 412 L296 296 Z" fill="{aba}" stroke="{aba}" stroke-width="10" stroke-linejoin="round"/>' + raio(232, 232, 9, c))

def m5(f, c):  # 4 blocos, um deles é um balão (canto de fala)
    t, g, r = 140, 24, 44
    x0 = 256 - t - g / 2; x1 = 256 + g / 2
    bal = (f'<path d="M{x1+r} {x1} H{x1+t-r} A{r} {r} 0 0 1 {x1+t} {x1+r} V{x1+t-6} A6 6 0 0 1 {x1+t-6} {x1+t} H{x1+r} '
           f'A{r} {r} 0 0 1 {x1} {x1+t-r} V{x1+r} A{r} {r} 0 0 1 {x1+r} {x1} Z" fill="{f}"/>')
    return (f'<rect x="{x0}" y="{x0}" width="{t}" height="{t}" rx="{r}" fill="{f}"/><rect x="{x1}" y="{x0}" width="{t}" height="{t}" rx="{r}" fill="{f}"/>'
            f'<rect x="{x0}" y="{x1}" width="{t}" height="{t}" rx="{r}" fill="{f}"/>' + bal)

LOGOS = [("1", "balao-raio", "Balão com raio", "Conversa + energia. O raio atual, dentro de um balão.", m1),
         ("2", "bot-balao", "Bot em balão", "Balão com olhos e antena: o bot que mora na conversa.", m2),
         ("3", "b-letra", "B arredondado", "Só a letra, em traço grosso e redondo. A mais simples e a que mais aguenta tamanho pequeno.", m3),
         ("4", "figurinha", "Figurinha", "Quadrado com canto dobrado, como uma figurinha.", m4),
         ("5", "blocos", "Blocos", "Craft: 4 blocos, um deles é um balão de fala.", m5)]

def icone(mark, fundo, f, c, tam=512, raio_ic=0.22):
    s = tam / 512
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="{tam}" height="{tam}"><rect width="512" height="512" rx="{512*raio_ic:.0f}" fill="{fundo}"/>{mark(f, c)}</svg>')

def solta(mark, f, c):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">{mark(f, c)}</svg>'

import textwrap
H = 790
folha = [f'<svg xmlns="http://www.w3.org/2000/svg" width="1600" height="{H}" viewBox="0 0 1600 {H}"><rect width="1600" height="{H}" fill="#F7F8FC"/>',
         '<text x="40" y="56" font-family="Nunito" font-weight="800" font-size="30" fill="#16161D">BotCraft: 5 alternativas de logo</text>']
for i, (n, arq, nome, desc, m) in enumerate(LOGOS):
    x = 40 + i * 308
    for nome_arq, svg in ((f"logo-{n}-{arq}-icone.svg", icone(m, COBALTO, "#FFFFFF", COBALTO)),
                          (f"logo-{n}-{arq}-escuro.svg", icone(m, FUNDO_ESC, CLARO, FUNDO_ESC)),
                          (f"logo-{n}-{arq}-marca.svg", solta(m, COBALTO, "#FFFFFF"))):
        open(os.path.join(AQUI, nome_arq), "w").write(svg)
    caixa = lambda fundo, f, c, tam, ox, oy, rr=0.22: (f'<g transform="translate({ox} {oy}) scale({tam/512})"><rect width="512" height="512" rx="{512*rr:.0f}" fill="{fundo}"/>{m(f, c)}</g>')
    folha.append(caixa(COBALTO, "#FFFFFF", COBALTO, 270, x, 90))
    folha.append(f'<text x="{x}" y="406" font-family="Nunito" font-weight="800" font-size="22" fill="#16161D">{n}. {nome}</text>')
    for li, linha in enumerate(textwrap.wrap(desc, 36)):
        folha.append(f'<text x="{x}" y="{432 + li*20}" font-family="Nunito" font-size="15" fill="#4B4D5C">{linha}</text>')
    folha.append(caixa(FUNDO_ESC, CLARO, FUNDO_ESC, 126, x, 500))
    folha.append(caixa("#FFFFFF", COBALTO, "#FFFFFF", 126, x + 144, 500))
    folha.append(caixa(COBALTO, "#FFFFFF", COBALTO, 64, x, 664, 0.5))
    folha.append(caixa(COBALTO, "#FFFFFF", COBALTO, 64, x + 80, 664, 0.22))
    folha.append(caixa(COBALTO, "#FFFFFF", COBALTO, 40, x + 160, 676, 0.22))
folha.append('</svg>')
open(os.path.join(AQUI, "folha.svg"), "w").write("\n".join(folha))
subprocess.run(["rsvg-convert", "-w", "3200", os.path.join(AQUI, "folha.svg"), "-o", os.path.join(AQUI, "folha.png")], check=True)
print("ok")
