"""Les fonds de l'accueil (2560 x 880) : le bord de mer et l'espace. Le sujet reste à droite, le texte de l'accueil est à gauche.
Dessins originaux. Usage : python fonds.py dossier"""
import math, os, sys
from scenes import Dessin

NUIT = lambda r, g, b: (r*.30+5, g*.36+9, b*.55+24)
LUM = ('#ffd98a', '#ffcf7a', '#fff4d0', '#ffc86a', '#fff4d8', '#e0cfa8')

def scene(graine, m, teint=True, lum=()): return Dessin(graine, m, NUIT if m == 'n' and teint else None, LUM+tuple(lum))
def ciel(d, **c): d.o.append(f'<rect width="2560" height="880" fill="{d.degrade(*c[d.m], brut=True)}"/>')
def soleil(d, x, y, r=66): d.lueur(x, y, r*6.4, '#fff3c4', .9); d.rond(x, y, r, '#fff6d8')
def lune_(d, x, y, r=54): d.lueur(x, y, r*5.2, '#fff0c8', .6); d.rond(x, y, r, '#fff4d8'); [d.rond(x+a*r, y+b*r, k*r, '#e0cfa8', .6) for a, b, k in [(-.3, -.22, .2), (.35, .2, .26), (-.06, .5, .15)]]
def nuit(d, h=380, n=150): d.etoiles(n, h); d.effet('etoiles', 60, h, 500); d.effet('filante', 1300, 2300, 60, 220)
def nuages(d, l, c='#fff', a=.8):
    for k, (x, y, e) in enumerate(l): d.bouge('derive', 7+3*(k % 3)); d.nuage(x, y, e, c, a); d.pose()

def palmier(d, x, y, h, c='#2f7d4f', tronc='#8a5a3a', e=1, pli=20):
    d.tracé(f'M{x} {y} Q{x+pli} {y-h*.5:.0f} {x+pli*.4:.0f} {y-h}', t=tronc, e=20*e); X, Y = x+pli*.4, y-h; d.bouge('balance', 2.6, 5.5, pivot=(X, Y))
    for a, l, k in [(-168, 150, .34), (-140, 150, .2), (-112, 130, .1), (-68, 130, .1), (-40, 150, .2), (-12, 150, .34), (12, 120, .5), (168, 120, .5)]:
        a = math.radians(a); l *= e; mx, my = X+math.cos(a)*l*.6, Y+math.sin(a)*l*.75-26*e; fx, fy = X+math.cos(a)*l, Y+math.sin(a)*l*.5+k*l*.9
        d.tracé(f'M{X:.0f} {Y:.0f} Q{mx:.0f} {my:.0f} {fx:.0f} {fy:.0f} Q{mx:.0f} {my+34*e:.0f} {X:.0f} {Y:.0f}z', c)
    for a in (-9, 0, 9): d.rond(X+a*e, Y+9*e, 7*e, tronc)
    d.pose()

def immeuble(d, x, bas, l, h, mur, volet, toit='#c05a3c', cols=3, rangs=4, allume=.3, arcade=False, vitre='#33475f'):
    d.rect(x, bas-h, l, h, mur); d.rect(x+l*.86, bas-h, l*.14, h, '#3b1d3a', a=.13); d.tracé(f'M{x-10} {bas-h} h{l+20} l-16 -26 h{-(l-12)}z', toit); d.rect(x, bas-h, l, 8, '#fff', a=.25)
    rh = (h-(96 if arcade else 30))/rangs; pas = l/cols
    for r in range(rangs):
        for k in range(cols):
            w, hh = min(26, pas*.34), rh*.56; cx, cy = x+pas*(k+.5), bas-h+20+rh*r
            d.rect(cx-w/2, cy, w, hh, '#ffd98a' if d.r.random() < allume else vitre, 2); d.rect(cx-w/2-11, cy, 10, hh, volet, 1); d.rect(cx+w/2+1, cy, 10, hh, volet, 1)
            if r % 2: d.rect(cx-w/2-12, cy+hh, w+24, 5, '#3a2a3a', a=.5)
    if arcade:
        for k in range(cols): d.tracé(f'M{x+pas*(k+.5)-pas*.32:.0f} {bas} v-44 a{pas*.32:.0f} {pas*.32:.0f} 0 0 1 {pas*.64:.0f} 0 v44z', '#ffcf7a' if allume > .3 else '#4a2f3c')

def reflets(d, y0, y1, c, n, x0=0, x1=2560, a=.5):
    d.effet('reflets', x0, x1, y0, y1, c, n//2, a); n //= 2
    for _ in range(n): y = d.r.randint(y0, y1); l = d.r.randint(30, 60+(y-y0)//2); d.rect(d.r.randint(x0, x1-l), y, l, 4+(y-y0)//60, c, 3, round(d.r.uniform(.2, 1)*a, 2))

def promenade(m):
    d = scene(41, m); n = m == 'n'; ciel(d, j=('#2f86d0', '#86c5ea', '#fdebcb', '#fdebcb'), n=('#060b26', '#14235a', '#34508e', '#3a5590'))
    if n: nuit(d); lune_(d, 1330, 190)
    else: soleil(d, 1330, 210)
    nuages(d, [(300, 120, 1.2), (1000, 80, .8), (1640, 110, 1.1), (2280, 80, 1.3)], *(('#9fb0e0', .3) if n else ('#fff', .8)))
    d.tracé('M1180 480 q160 -26 300 -70 q140 -70 320 -90 q200 -70 420 -60 q200 -30 340 -10 v260 h-1380z', '#8fb6cf'); d.tracé('M1420 486 q200 -30 340 -80 q180 -70 420 -80 q200 -30 380 -10 v200 h-1140z', '#5f9a87')
    d.rect(0, 476, 2560, 260, d.degrade('#1f7fc0', '#29a9cf', '#6fdcd6')); reflets(d, 486, 650, '#ffffff', 90, 0, 1400, .3 if n else .55)
    if n: reflets(d, 484, 640, '#fff4d8', 40, 1230, 1430, .8)
    d.bouge('flotte', 5, 5, 3, 40, pivot=(296, 566)); d.tracé('M260 560 l70 0 l-10 16 h-50z', '#fff'); d.tracé('M296 556 v-92 l44 82z M290 548 l-26 0 26 -60z', '#fff'); d.pose()
    d.bouge('flotte', 4, 4.2, 4, -30, pivot=(1208, 566)); d.tracé('M1180 560 l54 0 l-8 13 h-38z', '#e0544b'); d.tracé('M1208 556 v-74 l36 66z', '#fff'); d.pose()
    # façades le long de la baie
    for x, l, h, m, v in [(1640, 74, 80, '#f6e3c0', '#7aa7a0'), (1720, 90, 104, '#f2c9a0', '#5b8f7e'), (1816, 84, 92, '#fbeed8', '#7d9fc0'), (1906, 100, 130, '#f4d9b8', '#4f8a78')]: immeuble(d, x, 590, l, h, m, v, cols=2, rangs=3, allume=.5 if n else 0)
    d.rect(2030, 380, 400, 230, '#fdf6ea'); d.rect(2030, 380, 400, 12, '#e9c9c0')
    for r in range(4):
        for k in range(10): d.rect(2046+k*38, 404+r*48, 20, 30, '#ffd98a' if n and d.r.random() < .55 else '#5f7f9a', 9); d.rect(2042+k*38, 436+r*48, 28, 4, '#c9b9a8')
    d.tracé('M2024 380 h412 l-22 -40 h-368z', '#8fa3b5')
    for x in range(2064, 2420, 44): d.tracé(f'M{x} 372 v-18 a10 10 0 0 1 20 0 v18z', '#fdf6ea')
    d.rect(2008, 330, 92, 280, '#fdf6ea'); d.tracé('M2000 332 q2 -92 54 -100 q52 8 54 100z', '#e79a9e'); d.tracé('M2030 332 q0 -80 24 -100 q24 20 24 100', t='#f7c5c4', e=5); d.rect(2046, 204, 16, 32, '#8ec3a7', 6); d.rond(2054, 200, 7, '#f0c04a')
    for r in range(5): d.rect(2024, 350+r*50, 18, 30, '#ffd98a' if n else '#5f7f9a', 9); d.rect(2064, 350+r*50, 18, 30, '#5f7f9a', 9)
    immeuble(d, 2446, 610, 130, 250, '#f3c08f', '#4f8a78', cols=3, rangs=5, allume=.5 if n else 0)
    d.tracé('M1560 600 Q2000 560 2560 604 V880 H980 Q1220 660 1560 600z', '#e9d9bd'); d.tracé('M1560 600 Q1220 660 980 880 H900 Q1160 650 1548 596z', '#fff'); d.tracé('M1700 640 Q2100 612 2560 660 V700 Q2100 646 1660 676z', '#c9b498', a=.6)
    if n:
        for x in range(1650, 2560, 124): d.rect(x-2, 552, 5, 62, '#5a6478'); d.lueur(x, 550, 70, '#ffd98a', .9); d.rond(x, 550, 8, '#fff4d0')
    for x, y, h, e in [(1700, 640, 190, .7), (1900, 650, 230, .85), (2180, 670, 270, 1), (2490, 700, 320, 1.2)]: d.rond(x+30, y+4, 70*e, '#8f7a63', .35, ry=9*e); palmier(d, x, y, h, '#2f8a57', '#94683f', e, 26)
    for x, y, e in [(1330, 800, 1.5), (1530, 790, 1.5), (1790, 812, 1.6)]:
        d.groupe(x, y, e); d.rond(6, 6, 62, '#8f7a63', .3, ry=9); d.tracé('M-44 0 L-36 -52 M44 0 L36 -52 M-30 6 L-24 -46 M30 6 L24 -46', t='#0f4fa8', e=7); d.rect(-46, -58, 92, 13, '#1f6fd6', 5); d.rect(-42, -124, 84, 60, '#1f6fd6', 7); [d.rect(-34, -116+k*17, 68, 9, '#5fa4f4', 4) for k in range(3)]; d.tracé('M-48 -84 v30 M48 -84 v30', t='#0f4fa8', e=8); d.fin()
    if not n: d.bouge('flotte', 16, 9, 2, 90); d.groupe(1640, 330, 1); [d.tracé(f'M{a} {b} q14 -14 26 0 q12 -14 26 0', t='#fff', e=5) for a, b in [(0, 0), (-160, 40), (-90, -40)]]; d.fin(); d.pose()
    return d

def vieuxnice(m):
    d = scene(42, m); j, n = m == 'j', m == 'n'; ciel(d, j=('#2f86d0', '#86c5ea', '#d8ecf0', '#fdebcb'), s=('#2a2560', '#8d4a8c', '#f07d62', '#ffc887'), n=('#060b26', '#141f52', '#2f3a7c', '#4a4a8c'))
    if j: soleil(d, 1080, 190); nuages(d, [(300, 90, 1.1), (1420, 80, .9), (2200, 70, 1.1)])
    elif n: nuit(d); lune_(d, 1080, 180)
    else: d.etoiles(50, 200); d.lueur(1080, 560, 620, '#ffd38a', .95); d.rond(1080, 560, 74, '#fff0c8'); nuages(d, [(500, 100, 1.2), (1700, 80, 1)], '#ffb8a8', .45)
    d.crete(600, 40, dict(j='#8fb6cf', s='#8a4a78', n='#7a8ac0')[m], 5); d.o.append(f'<rect y="640" width="2560" height="240" fill="{d.degrade(*dict(j=("#1f7fc0", "#29a9cf", "#4fc3d6"), s=("#e07a63", "#6f3a78", "#35255f"), n=("#1c2c66", "#101a44", "#0a1230"))[m], brut=True)}"/>'); reflets(d, 650, 860, dict(j='#ffffff', s='#ffd79a', n='#fff4d8')[m], 90, 500, 1440, .6 if j else .8)
    d.tracé('M1460 660 q160 -300 420 -390 q300 -90 700 -20 v420z', '#4a3a5f' if m == 's' else '#5f8f6a'); d.r.seed(3)
    for _ in range(46): x = d.r.randint(1620, 2540); d.rond(x, d.r.randint(max(270, 640-(x-1460)), 520), d.r.randint(24, 44), d.r.choice(['#3f4a5c', '#4b5a60', '#38425a'] if m == 's' else ['#3f8a5a', '#5fa35f', '#357a52']))
    d.rect(2300, 170, 100, 130, '#c79a7a'); [d.rect(2296+k*28, 154, 18, 22, '#c79a7a') for k in range(4)]; d.rect(2340, 220, 20, 40, '#5a3a4a', 9)
    # la tour et le dôme de tuiles vernies
    d.rect(1980, 290, 84, 400, '#f2c48d'); d.rect(2046, 290, 18, 400, '#3b1d3a', a=.15); d.rect(1970, 286, 104, 14, '#fff0d8'); d.rect(2004, 316, 36, 62, '#5a3552', 18); d.rond(2022, 420, 22, '#fff4dc'); d.tracé('M2022 420 v-14 M2022 420 l10 6', t='#5a3552', e=4); d.tracé('M1984 286 q0 -56 38 -66 q38 10 38 66z', '#5c9a86'); d.rect(2018, 192, 8, 30, '#f0c04a', 3)
    d.tracé('M2110 470 q0 -112 92 -124 q92 12 92 124z', '#4f8f86')
    for r in range(5):
        for k in range(-4+r//2, 5-r//2): d.tracé(f'M{2202+k*20*(1-r*.07):.0f} {462-r*22} l9 -10 9 10 -9 10z', ['#f0c04a', '#e8785a', '#8fd0b5'][(r+k) % 3], a=.85)
    d.rect(2186, 318, 32, 34, '#f2c48d', 4); d.tracé('M2182 320 q20 -34 40 0z', '#4f8f86'); d.rect(2100, 468, 204, 30, '#fff0d8')
    for x, l, h, mur, v in [(1500, 120, 190, '#e98f5a', '#3f7f6d'), (1628, 104, 250, '#f4c069', '#3f7f6d'), (1740, 130, 220, '#e2695a', '#4f8f9a'), (1878, 112, 290, '#f6d9a0', '#3f7f6d'), (1998, 130, 240, '#ee9f77', '#5b7fae'), (2136, 116, 300, '#d9584f', '#3f7f6d'), (2260, 134, 250, '#f7c98a', '#4f8f9a'), (2402, 170, 320, '#ea8a62', '#3f7f6d')]: immeuble(d, x, 760, l, h, mur, v, '#a8452f', cols=3 if l > 115 else 2, rangs=4, allume=dict(j=0, s=.5, n=.7)[m], arcade=True)
    d.tracé('M1460 760 H2560 V880 H1400z', '#6a4560' if m == 's' else '#c9a890'); [d.rect(1440+i*96, 790+(i % 3)*26, 70, 8, '#8f6480' if m == 's' else '#a98a76', 3, .7) for i in range(12)]
    for x0, x1, y in [(1620, 1880, 560), (1990, 2270, 540)]:
        d.tracé(f'M{x0} {y} Q{(x0+x1)//2} {y+34} {x1} {y}', t='#fff', e=3, a=.8)
        for i, c in enumerate(['#fff', '#ffd23f', '#8fd0ff', '#ff8fa8', '#fff']): X = x0+30+i*(x1-x0-60)/4.6; t = (X-x0)/(x1-x0); Y = y+68*t*(1-t); d.bouge('balance', 7, 3.6, pivot=(X+17, Y)); d.tracé(f'M{X:.0f} {Y:.0f} h34 v{34+i%3*9} h-34z', c, a=.95); d.pose()
    d.tracé('M1480 690 Q1800 740 2050 684 Q2300 740 2560 690', t='#3a2348', e=4)
    P = [(1480+i/17*1080, 696+44*abs(math.sin(i/17*2*math.pi))) for i in range(18)]
    if not j:
        for z in (0, 1): d.bouge('scintille', .55, 3+z); [d.lueur(x, y, 38, '#ffd27a', .9) for x, y in P[z::2]]; d.pose()
    for x, y in P: d.rond(x, y, 6, '#fff4d0')
    for x, c in [(1660, '#e0454b'), (1930, '#fff'), (2200, '#2f8a9a')]:
        d.tracé(f'M{x-80} 800 L{x} 752 L{x+80} 800z', c); d.rect(x-3, 756, 6, 96, '#2f1f3a'); d.rond(x, 836, 34, '#fff0d8', ry=8); [d.rect(x+a-3, 836, 6, 30, '#2f1f3a') for a in (-52, 52)]; [d.rond(x+a, 836, 17, '#c98a4f', ry=6) for a in (-52, 52)]
    return d

def port(m):
    d = scene(43, m, False); n = m == 'n'; ciel(d, j=('#2f86d0', '#86c5ea', '#e4f0ea'), n=('#081230', '#1b2f66', '#3f5a92'))
    if n: nuit(d); lune_(d, 1240, 170, 62)
    else: soleil(d, 1240, 170, 60); nuages(d, [(400, 110, 1.2), (1560, 90, 1), (2300, 120, 1.2)])
    d.crete(500, 110, '#16264f' if n else '#8fb6b8', 12); d.crete(560, 40, '#101d40' if n else '#6f9f86', 4)
    for x, l, h, m in [(1230, 150, 150, '#a84a3f'), (1388, 150, 160, '#b8673f'), (1546, 170, 172, '#a84a3f'), (1724, 170, 172, '#c07a4a'), (1902, 180, 180, '#a84a3f'), (2090, 180, 180, '#b8673f'), (2278, 290, 200, '#a84a3f')]: immeuble(d, x, 610, l, h, m, '#2f5a5a', '#6f2f2f', cols=l//46, rangs=2, allume=.62 if n else 0, arcade=True, vitre='#1d2a4a' if n else '#3f5a70')
    d.tracé('M1880 416 h220 l-110 -56z', '#c98a5a'); d.rect(1950, 392, 80, 14, '#8f4a3a')
    d.rect(1190, 610, 1370, 22, '#5a4a58' if n else '#d8c4a4'); d.rect(0, 628, 2560, 252, d.degrade(*(('#1b2f66', '#0d1a40') if n else ('#2f9fd0', '#1a6fa8')))); d.r.seed(8)
    for _ in range(150): x = d.r.randint(1220, 2540); y = d.r.randint(638, 860); d.rect(x, y, d.r.randint(24, 70), 5, d.r.choice(['#ffcf7a', '#ffcf7a', '#e8785a', '#8fb0e8'] if n else ['#fff', '#b8e4f4', '#e8a07a']), 3, round(d.r.uniform(.15, .65 if n else .4), 2))
    d.effet('reflets', 1220, 2540, 640, 860, '#ffcf7a' if n else '#ffffff', 60, .6)
    reflets(d, 640, 860, '#fff4d8', 26, 1140, 1330, .7)
    for x in range(1270, 2560, 160): d.rect(x-3, 540, 6, 72, '#1a1630'); n and d.lueur(x, 536, 60, '#ffd98a', .95); d.rond(x, 536, 8, '#fff4d0')
    def pointu(x, y, e, c, c2, mx=1):
        d.groupe(x, y, e, 0, mx); d.bouge('flotte', 6, 4.6, 2.2, 5, pivot=(0, 10)); d.tracé('M-150 24 q150 40 290 -2', t='#060d24', e=18, a=.5); d.tracé('M30 -26 v-190', t='#d9b48a', e=8); d.tracé('M-96 -34 L110 -226', t='#d9b48a', e=7); d.tracé('M-88 -38 Q10 -100 104 -218 Q20 -140 -88 -38z', '#fff0d8'); d.tracé('M30 -212 L134 -44 M30 -212 L-140 -40', t='#fff', e=2, a=.5)
        d.tracé('M-158 -46 Q-140 26 -96 30 H92 Q136 20 156 -62 Q60 -26 -40 -28 Q-110 -28 -158 -46z', c); d.tracé('M-158 -46 Q-110 -28 -40 -28 Q60 -26 156 -62', t=c2, e=11); d.tracé('M-140 0 Q0 24 142 -16', t='#fff', e=6, a=.8); d.tracé('M150 -60 v-26', t=c2, e=9); d.rond(112, -20, 7, '#fff'); d.rond(114, -20, 3.5, '#101020'); d.pose(); d.fin()
    pointu(1430, 720, 1, '#2f7fd0', '#ffd23f'); pointu(2380, 716, 1, '#3aa86a', '#fff', -1); pointu(1900, 740, 1.15, '#e0454b', '#ffd23f'); pointu(1580, 836, 1.3, '#f2a53a', '#2f5fb0', -1); pointu(2200, 846, 1.35, '#3fb6c0', '#fff')
    return d

def saturne(m):
    d = scene(51, m, False); ciel(d, j=('#3f3aa0', '#9a62c8', '#f4a0b8', '#ffd0b0'), n=('#05061a', '#140c38', '#0a0a26')); d.lueur(1500, 700, 760, '#7a3cff', .5); d.lueur(2380, 180, 620, '#ff4f9a', .45); d.lueur(1900, 420, 700, '#3d7bff', .4); d.etoiles(330 if m == 'n' else 90, 880); d.effet('etoiles', 80 if m == 'n' else 30, 880, 0); d.effet('filante', 900, 1500, 60, 300)
    for x, y, r in [(1240, 170, 9), (2460, 560, 11), (1420, 420, 7), (980, 640, 7), (2160, 90, 8)]: d.bouge('scintille', .2, 4); d.lueur(x, y, r*6, '#fff', .7); d.tracé(f'M{x} {y-r*2.6} Q{x} {y} {x+r*2.6} {y} Q{x} {y} {x} {y+r*2.6} Q{x} {y} {x-r*2.6} {y} Q{x} {y} {x} {y-r*2.6}z', '#fff'); d.pose()
    x, y = 1900, 430; d.groupe(x, y, 1, -18); an = [(470, 118, 30, '#f7d9a8', .95), (416, 104, 34, '#d99f7a', .85), (364, 91, 22, '#f2c48d', .9), (330, 82, 12, '#a87a9a', .7)]
    moitie = lambda s: [d(f'<path d="M{-a} 0 A{a} {b} 0 0 {s} {a} 0" fill="none" stroke="{c}" stroke-width="{e}" opacity="{o}"/>') for a, b, e, c, o in an]
    moitie(1); d.fin(); d.lueur(x, y, 420, '#ffcf8a', .35)
    d(f'<clipPath id="pl"><circle cx="{x}" cy="{y}" r="232"/></clipPath><g clip-path="url(#pl)"><g transform="rotate(-18 {x} {y})">')
    for k, (c, h) in enumerate([('#ffe3b0', 70), ('#f2b27a', 60), ('#ffd49a', 50), ('#e08f6a', 70), ('#f7c48a', 60), ('#c9708a', 60), ('#e8a07a', 50), ('#a8588a', 90)]): yy = y-245+sum([70, 60, 50, 70, 60, 60, 50, 90][:k]); d.tracé(f'M{x-260} {yy} q130 {16 if k%2 else -16} 260 0 t260 0 v{h+20} h-520z', c)
    d.rond(x+70, y+58, 46, '#c9605a', .8, ry=20); d('</g>'); d.rond(x+120, y+90, 330, '#12082c', 0); d(f'<circle cx="{x-90}" cy="{y-80}" r="330" fill="none" stroke="#12082c" stroke-width="190" opacity=".5"/></g>')
    d.groupe(x, y, 1, -18); moitie(0); d.fin()
    d.bouge('flotte', 12, 12, 0, 10); d.rond(1370, 640, 58, '#8fb0e8'); d.rond(1384, 652, 44, '#5f7fc8', .6); [d.rond(a, b, r, '#4a66a8', .6) for a, b, r in [(1350, 624, 12), (1384, 660, 15), (1392, 620, 7)]]; d.pose(); d.bouge('flotte', 9, 9, 0, 14); d.rond(2430, 330, 34, '#ff9b8a'); d.rond(2440, 338, 25, '#d9605f', .6); d.pose()
    d.groupe(1540, 200, 1.15, 58); d.bouge('scintille', .5, .5); d.lueur(0, 116, 90, '#ffb03b', 1); d.tracé('M-20 60 Q0 170 20 60z', '#ffb03b'); d.tracé('M-10 60 Q0 122 10 60z', '#fff3c4'); d.pose(); d.bouge('flotte', 2, 1.3, .6); d.tracé('M-32 60 Q-46 -50 0 -108 Q46 -50 32 60z', '#f5f0ff'); d.tracé('M-23 -60 Q-12 -92 0 -108 Q12 -92 23 -60z', '#ff4f6d'); d.tracé('M-34 14 L-64 72 L-31 60z M34 14 L64 72 L31 60z', '#ff4f6d'); d.rond(0, -22, 17, '#2a2f6a'); d.rond(0, -22, 12, '#6fd6ff'); d.pose(); d.fin(); d.tracé('M1180 420 Q1330 330 1440 262', t='#fff', e=5, a=.35, plus='stroke-dasharray="3 22"')
    return d

def lune(m):
    d = scene(52, m, False); n = m == 'n'; ciel(d, j=('#16245a', '#3f62b0', '#8fb4e4'), n=('#03040f', '#0b1030', '#1c2350')); d.lueur(1500, 260, 700, '#4a6cff', .35); d.etoiles(300 if n else 60, 640); d.effet('etoiles', 90 if n else 16, 620, 0); n and d.effet('filante', 1800, 2400, 60, 260); n or (d.lueur(2330, 130, 560, '#fff3cf', 1), d.rond(2330, 130, 60, '#fffdf2'))
    d.bouge('derive', 26); d.rect(300, 96, 34, 26, '#e9ebf8', 5); d.rect(262, 101, 32, 15, '#6fa8ff', 2); d.rect(340, 101, 32, 15, '#6fa8ff', 2); d.tracé('M317 96 v-14', t='#e9ebf8', e=4); d.pose()
    x, y = 1540, 270; d.lueur(x, y, 380, '#5fc0ff', .75); d.defs.append(f'<clipPath id="te"><circle cx="{x}" cy="{y}" r="190"/></clipPath>'); d.bouge('tourne', 420, pivot=(x, y)); d('<g clip-path="url(#te)">'); d.rond(x, y, 190, '#2478d0')
    for p in ['M1390 170 q60 -70 130 -50 q50 30 20 70 q-40 20 -50 60 q-60 30 -90 -10z', 'M1560 210 q70 -40 130 0 q60 50 20 120 q-40 60 -80 100 q-50 -20 -40 -90 q-60 -40 -30 -130z', 'M1420 340 q50 -10 70 40 q-10 60 -50 70 q-40 -40 -20 -110z']: d.tracé(p, '#4fb872')
    for a, b, l in [(1420, 230, 120), (1560, 330, 150), (1470, 130, 100), (1610, 170, 90), (1470, 410, 130)]: d.rect(a, b, l, 16, '#fff', 8, .75); d.rect(a+26, b-12, l*.5, 16, '#fff', 8, .75)
    d('</g>'); d.pose(); d.bouge('fixe'); d('<g clip-path="url(#te)">'); d.lueur(x-60, y-70, 200, '#bfeaff', .5); d(f'<circle cx="{x-70}" cy="{y-60}" r="270" fill="none" stroke="#020418" stroke-width="150" opacity=".55"/></g>'); d.pose()
    d.crete(640, 60, '#565c86' if n else '#9aa0c4', 4); d.tracé('M0 740 Q700 670 1300 700 T2560 660 V880 H0z', d.degrade(*(('#b9bcd6', '#6f7399') if n else ('#f2f0f4', '#b4b4cc')))); d.r.seed(5)
    for a, b, r in [(1240, 780, 62), (1560, 830, 84), (2440, 800, 74), (760, 800, 58), (2060, 850, 44), (1420, 735, 28), (380, 830, 70)]: d.rond(a, b, r, '#565a80' if n else '#9496b4', ry=r*.3); d.rond(a, b+r*.07, r*.86, '#8a8eb4' if n else '#c8c8dc', ry=r*.2)
    # l'astronaute dans sa chaise longue
    d.groupe(2010, 760, 1.5); d.rond(0, 22, 200, '#2c3056', .5, ry=17); d.tracé('M-150 14 L-40 -52 M-90 -50 L10 20 M60 -40 L20 18 M150 -120 L96 16', t='#d9dcf0', e=8); d.tracé('M-170 -40 L40 -40 L150 -140', t='#ff6f5c', e=17); d.tracé('M-60 -40 h40 M10 -40 l22 0 M74 -72 l24 -22', t='#fff0d8', e=17)
    d.tracé('M20 -76 L-70 -84 L-150 -62', t='#f2f3fb', e=42); d.tracé('M-150 -84 v34', t='#c9cce4', e=28); d.tracé('M22 -74 L92 -136', t='#f2f3fb', e=74); d.rect(92, -128, 40, 52, '#9da2c4', 12); d.rond(110, -192, 52, '#f7f8ff'); d.tracé('M66 -206 q14 -34 54 -26 q28 12 22 46 q-12 28 -44 22 q-32 -10 -32 -42z', '#1b2450'); d.tracé('M78 -206 q12 -20 34 -16', t='#8fd6ff', e=6); d.rond(92, -190, 11, '#3f8fe0', .9); d.tracé('M70 -122 Q10 -118 -24 -132', t='#e0e3f4', e=26); d.rect(18, -104, 22, 16, '#ff6f5c', 4)
    d.groupe(-46, -150, 1, -12); d.rect(-9, -8, 32, 40, '#ff6f5c', 6); d.tracé('M10 -8 L24 -44', t='#fff', e=5); d.fin(); d.fin()
    d.groupe(2400, 690, 1.15); d.tracé('M0 20 V-170', t='#e9ebf8', e=8); d.bouge('balance', 3, 4, pivot=(2, -132)); d.tracé('M4 -166 h108 q-14 34 0 68 h-108z', '#ff6f5c'); d.rond(52, -132, 18, '#fff0d8'); d.pose(); d.fin()
    d.groupe(1240, 706, 1); d.tracé('M-50 20 L-26 -30 M50 20 L26 -30 M0 14 V-30', t='#c9a44a', e=8); d.tracé('M-56 -30 h112 l-16 -52 h-80z', '#f2c04a'); d.tracé('M-36 -82 h72 l-14 -40 h-44z', '#e9ebf8'); d.rond(0, -100, 11, '#24306a'); d.tracé('M14 -120 l22 -34', t='#e9ebf8', e=5); d.rond(38, -158, 9, '#ff6f5c'); d.fin()
    return d

def galaxie(m):
    d = scene(53, m, False); n = m == 'n'; ciel(d, j=('#4f7fd8', '#9ab4f4', '#f4c4dc', '#ffe4c4'), n=('#04051a', '#1a1348', '#4a2a70', '#b0567a')); d.etoiles(320 if n else 40, 620); n and (d.effet('etoiles', 90, 560, 0), d.effet('filante', 900, 1500, 40, 260)); N = '#0b0720' if n else '#28486a'; d.bouge('balance', 2, 50, pivot=(1820, 320)); d(f'<g opacity="{1 if n else .6}">'); d.lueur(1820, 320, 560, '#8d5cff' if n else '#ffffff', .55); d.lueur(1820, 320, 300, '#ffd9f0', .8); r = d.r; t = math.radians(-20)
    for bras in range(3):
        for i in range(620):
            u = i/620; a = bras*2*math.pi/3+u*7.2+r.gauss(0, .16+.1*u); q = 30+u*500+r.gauss(0, 16+20*u); X, Y = math.cos(a)*q, math.sin(a)*q*.4
            d(f'<circle cx="{1820+X*math.cos(t)-Y*math.sin(t):.0f}" cy="{320+X*math.sin(t)+Y*math.cos(t):.0f}" r="{r.choice([1.6,2,2.6,3.4,5]) * (1.25-u*.6):.1f}" fill="{r.choice(["#fff","#ffe2c0","#ffb0d8","#c9a8ff","#8fc8ff"])}" opacity="{r.uniform(.35,.95)*(1.05-u*.6):.2f}"/>')
    d.rond(1820, 320, 60, '#fff6e6', .9, ry=36); d.lueur(1820, 320, 150, '#fff6e6', 1); d('</g>'); d.pose(); d.bouge('fixe')
    for x, y, l in [(1180, 150, 170), (2420, 110, 130)]: d.tracé(f'M{x} {y} l{-l} {l*.42:.0f} l{l-6} {-l*.42+7:.0f}z', '#fff', a=.8); d.rond(x, y, 6, '#fff')
    d.crete(640, 130, '#3a2160' if n else '#9a94d0', 7); d.crete(710, 90, '#241644' if n else '#6f86bc', 16); d.crete(790, 30, '#120b2a' if n else '#4a7a8a', 9)
    d.r.seed(2)
    for i in range(34):
        x = d.r.choice([d.r.randint(1080, 1560), d.r.randint(2280, 2560)]); y = 838+d.r.randint(-10, 30); h = d.r.randint(70, 150); [d.tracé(f'M{x-h*.3*(1-k*.22):.0f} {y-h*k*.25:.0f} L{x} {y-h*(k*.25+.45):.0f} L{x+h*.3*(1-k*.22):.0f} {y-h*k*.25:.0f}z', N) for k in range(3)]
    n and d.lueur(1960, 800, 240, '#ffb45c', .8); d.tracé('M1850 830 L1960 690 L2090 830z', '#ff9d4a'); d.tracé('M1960 690 L2090 830 L2030 830z', '#d9682b'); d.tracé('M1930 830 L1960 716 L1992 830z', '#fff0c0')
    d.groupe(1750, 832, 1.15); d.tracé('M0 -80 L-26 0 M0 -80 L28 0 M0 -80 V0', t=N, e=6); d.tracé('M-34 -62 L44 -122', t=N, e=22); d.tracé('M30 -112 L52 -128', t=N, e=30); d.groupe(-82, 0); d.tracé('M-12 0 V-40 M12 0 V-40', t=N, e=13); d.tracé('M0 -44 V-82', t=N, e=36); d.rond(6, -116, 19, N); d.tracé('M8 -80 L42 -70', t=N, e=12); d.fin(); d.fin()
    d.pose(); n and d.effet('montee', 1500, 2300, 640, 860, '#ffe08a', 22, 9, 4)
    return d

FONDS = dict(promenade=promenade, vieuxnice=vieuxnice, port=port, saturne=saturne, lune=lune, galaxie=galaxie)
if __name__ == '__main__':
    for n, f in FONDS.items():
        for m in 'jsn' if n == 'vieuxnice' else 'jn': f(m).sauver(os.path.join(sys.argv[1], f'fond_{n}_{m}'))
