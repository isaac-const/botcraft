#!/usr/bin/env python3
"""Mistura do logo 2 (bot) com o 4 (figurinha de canto dobrado), nas 3 cores: cobalto, branco e azul-claro. Uso: python3 logo/gerar_mistura.py"""
import os, subprocess, textwrap
AQUI = os.path.dirname(os.path.abspath(__file__))
COBALTO, CLARO, FUNDO_ESC = "#2745C9", "#DDE3FF", "#101216"
RAIO = "M13,3L5,13h6l-1,8 8,-10h-6z"

def mistura(a, b, t):
    ca = [int(a[k:k+2], 16) for k in (1, 3, 5)]; cb = [int(b[k:k+2], 16) for k in (1, 3, 5)]
    return "#" + "".join(f"{round(x*(1-t)+y*t):02X}" for x, y in zip(ca, cb))

def corpo(f, c, y0=140, y1=428, canto=80):
    """Figurinha: quadrado arredondado com o canto de baixo à direita dobrado.
    A aba é o canto refletido na diagonal: seus vértices ficam exatamente sobre o contorno do corpo (sem traço, para não vazar)."""
    aba = mistura(f, c, .45); r = 80; rr = 9
    p1 = (412, y1 - canto); p2 = (412 - canto, y1); p3 = (412 - canto, y1 - canto)
    return (f'<path d="M{100+r} {y0} H{412-r} A{r} {r} 0 0 1 412 {y0+r} V{p1[1]} L{p2[0]} {y1} H{100+r} A{r} {r} 0 0 1 100 {y1-r} V{y0+r} A{r} {r} 0 0 1 {100+r} {y0} Z" fill="{f}"/>'
            f'<path d="M{p1[0]} {p1[1]} L{p3[0]+rr} {p3[1]} Q{p3[0]} {p3[1]} {p3[0]} {p3[1]+rr} L{p2[0]} {p2[1]} Z" fill="{aba}"/>')

def olhos(c, y=268):
    return f'<circle cx="198" cy="{y}" r="28" fill="{c}"/><circle cx="314" cy="{y}" r="28" fill="{c}"/>'

def antena(f):
    return f'<path d="M256 140 V96" stroke="{f}" stroke-width="22" stroke-linecap="round"/><circle cx="256" cy="78" r="27" fill="{f}"/>'

def raio_antena(f):
    s = 6.2
    return f'<path d="{RAIO}" fill="{f}" stroke="{f}" stroke-width="2" stroke-linejoin="round" transform="translate({256-11.5*s:.1f} {70-12*s+6:.1f}) scale({s})"/>'

def a(f, c):  # figurinha-bot: olhos e antena
    return corpo(f, c) + olhos(c) + antena(f)
def b(f, c):  # só olhos, mais limpo
    return corpo(f, c, 112, 412) + olhos(c, 252)
def d(f, c):  # olhos e raio no lugar da antena
    return corpo(f, c) + olhos(c) + raio_antena(f)

OPC = [("A", "Figurinha-bot", "Olhos e antena sobre a figurinha com canto dobrado. É o 2 dentro do 4.", a),
       ("B", "Só olhos", "A figurinha com dois olhos, sem antena. A mais limpa e a que aguenta tamanho pequeno.", b),
       ("C", "Bot com raio", "Olhos e um raio no lugar da antena, ligando ao raio do app.", d)]

def caixa(m, fundo, f, c, tam, ox, oy, rr=0.22):
    return f'<g transform="translate({ox} {oy}) scale({tam/512})"><rect width="512" height="512" rx="{512*rr:.0f}" fill="{fundo}"/>{m(f, c)}</g>'

W, H = 1000, 790
sv = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><rect width="{W}" height="{H}" fill="#F7F8FC"/>',
      '<text x="40" y="56" font-family="Nunito" font-weight="800" font-size="30" fill="#16161D">BotCraft: bot + figurinha</text>']
for i, (n, nome, desc, m) in enumerate(OPC):
    x = 40 + i * 316
    nm = {"A": "bot-figurinha", "B": "so-olhos", "C": "bot-raio"}[n]
    for sufixo, svg in (("icone", caixa(m, COBALTO, "#FFFFFF", COBALTO, 512, 0, 0)), ("escuro", caixa(m, FUNDO_ESC, CLARO, FUNDO_ESC, 512, 0, 0)),
                        ("marca", f'<g>{m(COBALTO, "#FFFFFF")}</g>')):
        open(os.path.join(AQUI, f"logo-mistura-{n}-{nm}-{sufixo}.svg"), "w").write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">{svg}</svg>')
    sv.append(caixa(m, COBALTO, "#FFFFFF", COBALTO, 280, x, 90))
    sv.append(f'<text x="{x}" y="406" font-family="Nunito" font-weight="800" font-size="22" fill="#16161D">{n}. {nome}</text>')
    for li, linha in enumerate(textwrap.wrap(desc, 36)):
        sv.append(f'<text x="{x}" y="{432 + li*20}" font-family="Nunito" font-size="15" fill="#4B4D5C">{linha}</text>')
    sv.append(caixa(m, FUNDO_ESC, CLARO, FUNDO_ESC, 130, x, 520))
    sv.append(caixa(m, "#FFFFFF", COBALTO, "#FFFFFF", 130, x + 148, 520))
    sv.append(caixa(m, COBALTO, "#FFFFFF", COBALTO, 64, x, 684, 0.5)); sv.append(caixa(m, COBALTO, "#FFFFFF", COBALTO, 64, x + 80, 684)); sv.append(caixa(m, COBALTO, "#FFFFFF", COBALTO, 40, x + 160, 696))
sv.append('</svg>')
open(os.path.join(AQUI, "folha-mistura.svg"), "w").write("\n".join(sv))
subprocess.run(["rsvg-convert", "-w", "2000", os.path.join(AQUI, "folha-mistura.svg"), "-o", os.path.join(AQUI, "folha-mistura.png")], check=True)
print("ok")
