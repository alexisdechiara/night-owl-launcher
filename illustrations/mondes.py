"""Villes, nature et rêves (2560 x 880), avec les mêmes outils que fonds.py. Le sujet reste à droite.
Dessins originaux. Rendus par rendre.sh, comme les autres."""
import math
from fonds import scene, ciel, soleil, lune_, nuit, nuages, reflets

def sapin(d, x, y, h, c, neige=None):
    d.rect(x-h*.035, y-h*.1, h*.07, h*.12, '#4a3326')
    for k in range(4):
        l, b, t = h*(.27-.05*k), y-h*(.06+.2*k), y-h*(.42+.195*k)
        d.tracé(f'M{x-l:.0f} {b:.0f} Q{x} {b+h*.05:.0f} {x+l:.0f} {b:.0f} L{x} {t:.0f}z', c)
        if neige: d.tracé(f'M{x-l*.5:.0f} {(b+t)/2:.0f} L{x} {t:.0f} L{x+l*.5:.0f} {(b+t)/2:.0f} q{-l*.2:.0f} {h*.035:.0f} {-l*.34:.0f} 0 q{-l*.16:.0f} {h*.04:.0f} {-l*.32:.0f} 0 q{-l*.16:.0f} {h*.035:.0f} {-l*.34:.0f} 0z', neige)

def immeuble_haut(d, x, bas, l, h, c1, c2, cols, rangs, allume, eteint, lum=('#ffd98a', '#ffcf7a', '#fff4d0')):
    d.rect(x, bas-h, l, h, d.degrade(c1, c2)); d.rect(x+l*.8, bas-h, l*.2, h, '#0a0a24', a=.14); pas, rh = l/cols, (h-24)/rangs
    for r in range(rangs):
        for k in range(cols): on = d.r.random() < allume; d.rect(x+pas*k+pas*.24, bas-h+16+rh*r, pas*.52, rh*.5, d.r.choice(lum) if on else eteint, 1, 1 if on else .55)

def haussmann(d, x, bas, l, h, mur, n):
    d.rect(x, bas-h, l, h, mur); d.rect(x+l*.88, bas-h, l*.12, h, '#3b2a3a', a=.12); T = bas-h
    d.tracé(f'M{x-6} {T} L{x+12} {T-62} H{x+l-12} L{x+l+6} {T}z', '#6f86a0'); d.tracé(f'M{x+12} {T-62} L{x+30} {T-80} H{x+l-30} L{x+l-12} {T-62}z', '#8ba0b6'); d.rect(x-8, T-2, l+16, 9, '#fff6e6')
    for k in (x+34, x+l-58): d.rect(k, T-112, 26, 40, '#c98a6a'); [d.rect(k+3+8*i, T-122, 5, 12, '#a85f4a') for i in range(3)]
    cols = max(2, round(l/46)); pas = l/cols; rangs = 4; rh = (h-64)/rangs
    on = lambda p: '#ffd98a' if n and d.r.random() < p else '#5a7088'
    for k in range(cols): cx = x+pas*(k+.5); d.tracé(f'M{cx-11:.0f} {T-14} v-24 a11 11 0 0 1 22 0 v24z', '#fff6e6'); d.rect(cx-7, T-40, 14, 26, on(.5), 5)
    for r in range(rangs):
        for k in range(cols): cx = x+pas*(k+.5); cy = T+18+rh*r; d.rect(cx-13, cy-3, 26, rh*.76+3, '#fff6e6', 2); d.rect(cx-9, cy, 18, rh*.72, on(.55), 2); d.rect(cx-.8, cy, 1.6, rh*.72, '#fff6e6')
        if r in (0, 3): d.rect(x-3, T+18+rh*r+rh*.72, l+6, 4, '#2f3448'); [d.rect(x+i*7, T+18+rh*r+rh*.46, 1.6, rh*.28, '#2f3448') for i in range(int(l/7)+1)]; d.rect(x-3, T+18+rh*r+rh*.44, l+6, 2.5, '#2f3448')
    for k in range(cols): cx = x+pas*(k+.5); d.rect(cx-pas*.36, bas-40, pas*.72, 40, '#ffcf7a' if n else '#7a8fa0', 3); d.tracé(f'M{cx-pas*.42:.0f} {bas-42} h{pas*.84:.0f} l4 14 h{-(pas*.84+8):.0f}z', ['#b8404a', '#2f6f5f', '#c98a3a'][k % 3])

def treillis(d, pts, c, e):
    """Croisillons entre des couples (demi-largeur, hauteur)."""
    for (a, y), (b, z) in zip(pts, pts[1:]): d.tracé(f'M{-a} {y} L{b} {z} M{a} {y} L{-b} {z} M{-b} {z} H{b}', t=c, e=e)

def paris(m):
    d = scene(61, m); n = m == 'n'; ciel(d, j=('#5f9fe0', '#a9cdf0', '#f6d6d8', '#ffe4c4'), n=('#070b2a', '#1a2257', '#4a3f86', '#8a5a92'))
    if n: nuit(d); lune_(d, 1420, 170)
    else: soleil(d, 1420, 200, 58)
    nuages(d, [(260, 130, 1.3), (1060, 90, .9), (1660, 140, 1), (2360, 110, 1.4)], *(('#b0a8e0', .28) if n else ('#fff', .85)))
    d.crete(560, 60, '#b8bfe0', 6); d.r.seed(4)
    # le Sacré-Cœur, au loin sur sa butte
    d.groupe(200, 0); d.tracé('M1100 640 Q1300 470 1420 474 Q1560 480 1700 640z', '#9fb4c4'); d.tracé('M1376 484 v-34 h92 v34z M1392 450 q0 -46 30 -58 q30 12 30 58z M1362 456 q0 -26 13 -32 q13 6 13 32z M1456 456 q0 -26 13 -32 q13 6 13 32z M1419 396 v-16 h6 v16z', '#f4f2fa'); d.fin()
    x = 1080
    while x < 2560: l = d.r.randint(56, 104); h = d.r.randint(50, 96); d.rect(x, 660-h, l, h, '#d9cfd8'); d.tracé(f'M{x} {660-h} l8 -18 h{l-16} l8 18z', '#a9b4cc'); [d.rect(x+10+16*k, 672-h, 7, 11, '#ffd98a' if n and d.r.random() < .5 else '#9aa8bc') for k in range((l-16)//16)]; x += l
    # la tour
    d.lueur(1960, 420, 560, '#ffc86a' if n else '#fff4d8', .5 if n else .35); d.groupe(1960, 690, 1.12); F, O = ('#e0954a', '#a85a34') if n else ('#a07a62', '#7a5a50'); d.lum |= {F, O}
    d(f'<path fill-rule="evenodd" fill="{F}" d="M-176 0 Q-74 -176 -30 -400 L-11 -540 H11 L30 -400 Q74 -176 176 0 H108 Q88 -88 0 -92 Q-88 -88 -108 0z M-62 -152 H62 Q44 -210 36 -258 H-36 Q-44 -210 -62 -152z M-27 -282 H27 L15 -382 H-15z"/>')
    treillis(d, [(58, -154), (47, -206), (38, -258)], O, 4); treillis(d, [(27, -284), (21, -333), (16, -382)], O, 3); treillis(d, [(28, -404), (22, -450), (16, -496), (11, -538)], O, 3)
    for s in (-1, 1): d.tracé(f'M{s*158} -8 L{s*96} -46 M{s*116} -8 L{s*132} -52 L{s*84} -92 M{s*98} -50 L{s*108} -96 L{s*62} -134 M{s*72} -96 L{s*84} -140', t=O, e=4)
    d.tracé('M-108 0 Q-88 -88 0 -92 Q88 -88 108 0', t=O, e=6)
    for l, y, h in [(98, -152, 16), (54, -272, 13), (24, -396, 10), (15, -544, 12)]: d.rect(-l, y, 2*l, h, F, 3); d.rect(-l, y+h-4, 2*l, 4, O)
    d.tracé('M-9 -544 q9 -26 18 0z M-1.500 -556 v-44 h3 v44z', F); d.rect(-190, -10, 88, 22, O, 3); d.rect(102, -10, 88, 22, O, 3)
    if n:
        d.lueur(0, -600, 60, '#fff4d8', .9); d.r.seed(9)
        for z in range(3):
            d.bouge('scintille', .05, 1.6+z*.5)
            for _ in range(26): y = -d.r.randint(70, 530); w = 150*(1-min(1, -y/560))**1.7+8; X = d.r.choice([-1, 1])*w*d.r.uniform(.75, 1); d.rond(X, y, 3, '#fff4d0')
            d.pose()
    d.fin(); d.r.seed(5)
    for x in range(1500, 2560, 40): d.rond(x, 690, d.r.randint(26, 40), d.r.choice(['#5f9f6a', '#74b06f', '#4f8a5f']))
    for x, l, h, c in [(1120, 190, 210, '#f0dfc2'), (1318, 150, 236, '#e8d2b0'), (2262, 150, 250, '#f0dfc2'), (2420, 190, 280, '#e8d2b0')]: haussmann(d, x, 724, l, h, c, n)
    # les quais, le pont et la Seine
    d.rect(0, 716, 2560, 30, '#cdbfae'); d.rect(0, 712, 2560, 7, '#efe4d2'); d.o.append(f'<rect y="744" width="2560" height="136" fill="{d.degrade(*(("#2b3270", "#141a48") if n else ("#6fa8c8", "#3f7ba8")), brut=True)}"/>'); reflets(d, 752, 870, '#ffcf7a' if n else '#ffffff', 90, 0, 2560, .75 if n else .5)
    if n: reflets(d, 750, 876, '#ffb45c', 60, 1860, 2060, .9)
    for x in range(1130, 2560, 130): d.rect(x-2, 656, 5, 60, '#2f3448'); n and d.lueur(x, 652, 58, '#ffd98a', .9); d.rond(x, 652, 8, '#fff4d0')
    d.bouge('derive', 11); d.groupe(1400, 806, 1.15); d.tracé('M-190 0 H186 L160 34 H-166z', '#f7f2ea'); d.rect(-166, 12, 330, 7, '#c0474f'); d.tracé('M-140 0 L-126 -40 H110 L140 0z', '#8fc0dc'); d.rect(-130, -46, 246, 8, '#f7f2ea', 4); [d.rect(-116+k*34, -34, 22, 28, '#ffd98a' if n else '#c9e6f4', 3) for k in range(7)]; d.tracé('M-176 38 h330', t='#fff', e=4, a=.5); d.fin(); d.pose()
    if not n: d.bouge('flotte', 14, 8, 2, 70); d.groupe(1640, 300, 1); [d.tracé(f'M{a} {b} q12 -12 22 0 q10 -12 22 0', t='#4a5a78', e=4) for a, b in [(0, 0), (54, 26), (-48, 34)]]; d.fin(); d.pose()
    return d

def tokyo(m):
    d = scene(62, m); n = m == 'n'; ciel(d, j=('#6fa4ea', '#b8c4f4', '#ffd0dc', '#ffe6cc'), n=('#0a0824', '#2a1656', '#6a2a7c', '#c04a86'))
    if n: nuit(d, 300); d.lueur(1720, 640, 700, '#ff4fa0', .35)
    d.lum |= {'#ffe9d6', '#f0503f', '#fff4ee', '#c878a8', '#d890b8', '#b0689c', '#e4a8c8', '#e0604a'} if n else set()
    d.lueur(1500, 250, 420, '#ffb0a0' if n else '#fff0d8', .7); d.rond(1500, 250, 112, '#ffe9d6' if n else '#ff8a7a'); nuages(d, [(420, 130, 1.2), (1180, 190, 1.1), (1760, 110, .9), (2380, 90, 1.2)], *(('#c08ad8', .3) if n else ('#fff', .85)))
    # le mont Fuji
    d.tracé('M900 700 Q1240 560 1410 350 Q1450 330 1490 352 Q1660 560 2040 700z', d.degrade('#7a8fd0', '#b8b4e0')); d.tracé('M1410 350 Q1450 330 1490 352 Q1530 404 1572 450 l-34 -8 l-20 34 l-32 -36 l-28 44 l-30 -42 l-26 30 l-20 -36 l-46 24 Q1376 398 1410 350z', '#ffffff'); d.r.seed(7)
    for c1, c2, y0, a in [('#a8a8dc', '#c4b8e4', 700, .2), ('#7f86c4', '#a090cc', 730, .34)]:
        x = 1080
        while x < 2560: l = d.r.randint(54, 100); immeuble_haut(d, x, y0, l, d.r.randint(90, 230) if y0 == 700 else d.r.randint(70, 190), c1, c2, max(2, l//18), 9, a if n else 0, '#cfd4f0'); x += l+d.r.randint(0, 14)
    # la tour rouge et blanche
    d.groupe(1960, 730, 1.02); n and d.lueur(0, -330, 420, '#ff7a4a', .5); B = [(150, 0), (112, -90), (82, -180), (60, -260), (44, -340), (30, -420), (18, -500)]
    for i, ((a, y), (b, z)) in enumerate(zip(B, B[1:])):
        c = '#f0503f' if i % 2 == 0 else '#fff4ee'; d.tracé(f'M{-a} {y} L{-b} {z} M{a} {y} L{b} {z}', t=c, e=17-2*i); d.tracé(f'M{-a} {y} L{b} {z} M{a} {y} L{-b} {z}', t=c, e=5); d.tracé(f'M{-b} {z} H{b}', t=c, e=6)
    d.rect(-72, -296, 144, 40, '#fff4ee', 6); d.rect(-66, -286, 132, 16, '#ffd98a' if n else '#6f8fc0', 3); d.rect(-26, -520, 52, 24, '#fff4ee', 5); d.tracé('M0 -520 V-640', t='#f0503f', e=8); d.tracé('M0 -566 V-600', t='#fff4ee', e=8)
    if n: d.bouge('scintille', .1, 2); d.lueur(0, -642, 50, '#ff5a5a', 1); d.rond(0, -642, 6, '#ffd98a'); d.pose()
    d.fin()
    # immeubles proches et enseignes sans texte
    neon = ('#ff5ca8', '#4fd8ff', '#ffd23f', '#8f7bff', '#5cf0b0'); d.lum |= set(neon)
    for x, l, h, c1, c2 in [(1120, 120, 250, '#6a6fb4', '#4a4a8c'), (1250, 96, 330, '#8a76c0', '#5a4a94'), (1356, 130, 220, '#5a6ab0', '#3f4488'), (2160, 120, 300, '#7a70bc', '#4f4690'), (2430, 130, 390, '#6a6fb4', '#403f84')]: immeuble_haut(d, x, 780, l, h, c1, c2, l//22, 11, .55 if n else .06, '#a8b4e0')
    for k, (x, y, l, h) in enumerate([(1222, 560, 26, 150), (1330, 480, 28, 190), (1470, 590, 30, 130), (2136, 520, 28, 170), (2404, 440, 30, 220)]):
        c = neon[k % 5]; d.bouge('scintille', .55 if n else .95, 2.2+k*.6); n and d.lueur(x+l/2, y+h/2, h*.75, c, .55); d.rect(x, y, l, h, '#241a4a', 6); d.tracé(f'M{x+4} {y+4} h{l-8} v{h-8} h{-(l-8)}z', t=c, e=3)
        for i in range(int(h/30)-1): [d.rond(x+l/2, y+26+i*30, 7, c), d.rect(x+7, y+20+i*30, l-14, 12, c, 3), d.tracé(f'M{x+8} {y+32+i*30} L{x+l/2} {y+18+i*30} L{x+l-8} {y+32+i*30}z', c)][0] if i % 3 == 0 else d.rect(x+8, y+20+i*30, l-16, 5, c, 2) or d.rect(x+8, y+30+i*30, l-16, 5, c, 2)
        d.pose()
    # la pagode
    d.groupe(2290, 800, 1.06)
    for k in range(5):
        y, l = -k*78, 104-k*13; d.rect(-l*.62, y-60, l*1.24, 60, '#e0604a'); [d.rect(-l*.62+i*l*.31-3, y-60, 6, 60, '#a83a34') for i in range(5)]; d.rect(-l*.24, y-46, l*.48, 40, '#ffd98a' if n else '#fff0dc', 2); d.rect(-l*.62, y-12, l*1.24, 6, '#a83a34')
        d.tracé(f'M{-l*1.24:.0f} {y-58} Q{-l*.7:.0f} {y-66} {-l*.5:.0f} {y-90} H{l*.5:.0f} Q{l*.7:.0f} {y-66} {l*1.24:.0f} {y-58} q-6 -8 -4 -16 Q{l*.8:.0f} {y-50} 0 {y-50} Q{-l*.8:.0f} {y-50} {-l*1.24+4:.0f} {y-74} q2 8 -4 16z', '#3f4a78')
    d.tracé('M0 -400 V-486', t='#e0b04a', e=7); [d.rond(0, -416-i*13, 11-i, '#e0b04a', ry=4) for i in range(5)]; d.fin()
    d.tracé('M1040 880 Q1300 772 1720 784 T2560 772 V880z', '#7fae7a'); d.tracé('M1500 880 Q1800 812 2230 806 L2350 806 Q2060 830 1900 880z', '#e8dcc4')
    for x, y in [(1700, 816), (2010, 800), (1450, 850)]: d.groupe(x, y, 1); d.rect(-9, -40, 18, 42, '#a8a4b4', 3); d.rect(-19, -66, 38, 26, '#ffd98a' if n else '#d9d4e0', 3); d.tracé('M-30 -64 Q0 -92 30 -64z', '#8a86a0'); d.rect(-22, 0, 44, 9, '#8a86a0', 3); d.fin(); n and d.lueur(x, y-52, 80, '#ffd98a', .7)
    # cerisiers
    for x, y, e in [(1180, 850, 1), (1600, 836, .7), (2500, 850, 1.1)]:
        d.tracé(f'M{x} {y} Q{x-16*e} {y-70*e} {x+6*e} {y-130*e} M{x-4*e} {y-80*e} L{x-60*e} {y-140*e} M{x} {y-96*e} L{x+64*e} {y-150*e}', t='#5a3a4a', e=17*e); d.bouge('balance', 1.2, 6, pivot=(x, y))
        for _ in range(26): a, q = d.r.uniform(0, 6.3), d.r.uniform(0, 1)**.6; d.rond(x+math.cos(a)*q*108*e, y-164*e+math.sin(a)*q*58*e, d.r.randint(20, 36)*e, d.r.choice(['#c878a8', '#d890b8', '#b0689c', '#e4a8c8'] if n else ['#ffb8d0', '#ffcfe0', '#ff9fc0', '#ffe0ea']))
        d.pose()
    d.effet('chute', 1050, 2560, 560, 880, '#ffc4da', 34, 11, 5)
    return d

def newyork(m):
    d = scene(63, m); n = m == 'n'; ciel(d, j=('#4f9ae0', '#9fcaf0', '#fbe2cc'), n=('#060a24', '#1c2458', '#4f4488', '#b0627a'))
    if n: nuit(d, 320); lune_(d, 1300, 160, 62)
    else: soleil(d, 1300, 180)
    nuages(d, [(300, 110, 1.3), (980, 170, 1), (1700, 90, 1), (2300, 130, 1.3)], *(('#a8a0d8', .28) if n else ('#fff', .85))); d.r.seed(12); x = 1060
    while x < 2560: l = d.r.randint(50, 96); immeuble_haut(d, x, 690, l, d.r.randint(110, 280), '#a8bcd8', '#c4cce0', max(2, l//16), 12, .3 if n else 0, '#dfe8f4'); x += l
    for x, l, h, c1, c2 in [(1240, 84, 260, '#8a9cc4', '#a4b0d0'), (1360, 100, 330, '#7a88b4', '#98a2c8'), (1620, 96, 300, '#8a94c0', '#a4a8cc'), (1880, 110, 360, '#7684b4', '#949cc8'), (2170, 96, 320, '#8290bc', '#9ca8d0'), (2300, 120, 400, '#7280b0', '#8c98c4')]: immeuble_haut(d, x, 690, l, h, c1, c2, l//16, 17, .5 if n else .04, '#b8c8e4')
    # deux flèches Art déco
    d.groupe(1770, 690, 1); [immeuble_haut(d, -a, -y, 2*a, h, '#b89a8a', '#cdb4a0', a//8, r, .6 if n else .04, '#8a8498') for a, y, h, r in [(72, 0, 200, 8), (56, 190, 150, 6), (40, 330, 90, 4)]]; d.rect(-24, -470, 48, 54, '#d9c4b0'); d.tracé('M-18 -470 L-5 -520 H5 L18 -470z', '#e4d4c4'); d.tracé('M0 -518 V-592', t='#e4d4c4', e=6)
    if n: d.lueur(0, -470, 150, '#8fb0ff', .55); d.bouge('scintille', .1, 2.4); d.lueur(0, -594, 40, '#ff6a6a', 1); d.pose()
    d.fin(); d.groupe(2060, 690, 1); [immeuble_haut(d, -a, -y, 2*a, h, '#a4b0c8', '#bcc8d8', a//8, r, .6 if n else .04, '#8a98b4') for a, y, h, r in [(62, 0, 210, 8), (44, 200, 140, 6)]]
    for k in range(5): a = 42-k*8; d.tracé(f'M{-a} {-336-k*20} A{a} {a*1.05:.0f} 0 0 1 {a} {-336-k*20}z', '#dfe8f0' if k % 2 == 0 else '#b8c8d8'); n and [d.tracé(f'M{s*a*.55-5:.0f} {-342-k*20} l5 -13 l5 13z', '#fff4d0') for s in (-1, 0, 1)]
    d.tracé('M-6 -440 L0 -540 L6 -440z', '#dfe8f0'); d.fin()
    d.o.append(f'<rect y="690" width="2560" height="190" fill="{d.degrade(*(("#3a3a78", "#141a46") if n else ("#5fa8d0", "#2f78ac")), brut=True)}"/>'); reflets(d, 700, 870, '#ffcf7a' if n else '#ffffff', 120, 0, 2560, .75 if n else .5)
    # le pont suspendu, devant
    P, Q = '#b08470', '#8a6254'; Y = 752; T = [1330, 2290]
    cable = lambda x0, y0, x1, y1, c: f'M{x0} {y0} Q{(x0+x1)/2:.0f} {c} {x1} {y1}'
    H = 470; C = [(960, Y, T[0], H, 700), (T[0], H, T[1], H, 1004), (T[1], H, 2660, Y-40, 690)]
    for x0, y0, x1, y1, c in C:
        d.tracé(cable(x0, y0, x1, y1, c), t='#6a5a68', e=7)
        for i in range(1, int((x1-x0)/30)): u = i*30/(x1-x0); y = (1-u)**2*y0+2*u*(1-u)*c+u*u*y1; y < Y and d.tracé(f'M{x0+i*30} {y:.0f} V{Y}', t='#6a5a68', e=2, a=.8)
    d.rect(860, Y, 1700, 13, '#6a5a68'); d.rect(860, Y+13, 1700, 9, Q); [d.tracé(f'M{x} {Y+22} l16 -9 l16 9', t=Q, e=3) for x in range(860, 2560, 32)]
    for x in T:
        d.rect(x-62, H-6, 124, 400, P); d.rect(x+38, H-6, 24, 400, Q, a=.6); d.rect(x-72, H-18, 144, 18, Q, 2); d.rect(x-68, Y-6, 136, 14, Q)
        for s in (-1, 1): d.tracé(f'M{x+s*27-17} {Y-6} V{H+84} Q{x+s*27-15} {H+46} {x+s*27} {H+36} Q{x+s*27+15} {H+46} {x+s*27+17} {H+84} V{Y-6}z', '#3f3a6a' if n else '#bcd0e8')
        for k in range(9): d.rect(x-62, H+22+k*40, 124, 2, Q, a=.5)
        d.rect(x-80, 850, 160, 40, Q)
    if n:
        for z in (0, 1): d.bouge('scintille', .5, 3+z); [(d.lueur(x0+u*(x1-x0), (1-u)**2*y0+2*u*(1-u)*c+u*u*y1, 26, '#ffd98a', .9), d.rond(x0+u*(x1-x0), (1-u)**2*y0+2*u*(1-u)*c+u*u*y1, 4, '#fff4d0')) for x0, y0, x1, y1, c in C for i in range(z, 21, 2) for u in [i/20] if (1-u)**2*y0+2*u*(1-u)*c+u*u*y1 < Y]; d.pose()
    d.bouge('derive', 24); d.groupe(700, Y-3, .8); d.tracé('M-44 0 V-16 L-26 -18 L-14 -34 H18 L30 -18 L46 -14 V0z', '#ffc83a'); d.tracé('M-20 -18 L-11 -30 H1 V-18z M5 -18 V-30 H16 L24 -18z', '#3f4a68'); d.rect(-6, -40, 14, 6, '#fff4d0', 2); [d.rond(a, 0, 8, '#22223a') for a in (-26, 26)]; d.fin(); d.pose()
    d.bouge('flotte', 5, 5, 2, 60); d.groupe(1800, 836, 1.1); d.tracé('M-120 0 H124 L104 26 H-98z', '#e8713a'); d.rect(-92, -26, 176, 26, '#f7efe4', 4); d.rect(-64, -46, 116, 22, '#f7efe4', 4); [d.rect(-84+k*21, -19, 13, 11, '#ffd98a' if n else '#6f8fb0', 2) for k in range(8)]; d.rect(-14, -70, 22, 26, '#e8713a', 2); d.fin(); d.pose()
    return d

def montagne(m):
    d = scene(64, m); n = m == 'n'; d.teinte = d.teinte and (lambda r, g, b: (r*.5+6, g*.58+10, b*.72+26)); ciel(d, j=('#3f8fe0', '#93c6f4', '#e8f2fa'), n=('#050a24', '#16265e', '#4a62a0'))
    if n: nuit(d, 420, 220); lune_(d, 1240, 170, 60)
    else: soleil(d, 1240, 180, 60)
    nuages(d, [(340, 140, 1.2), (1060, 260, 1), (2440, 120, 1.1)], *(('#a8b8e8', .3) if n else ('#fff', .85)))
    def pic(x, y, l, b, c, o, s):
        """Un sommet : face claire, face à l'ombre, puis la neige."""
        q = d.r.uniform(-.1, .1)*l; d.tracé(f'M{x-l} {b} L{x-l*.52:.0f} {y+(b-y)*.46:.0f} L{x-l*.34:.0f} {y+(b-y)*.36:.0f} L{x} {y} L{x+l*.3:.0f} {y+(b-y)*.36:.0f} L{x+l*.5:.0f} {y+(b-y)*.44:.0f} L{x+l} {b}z', c); d.tracé(f'M{x} {y} L{x+l*.3:.0f} {y+(b-y)*.36:.0f} L{x+l*.5:.0f} {y+(b-y)*.44:.0f} L{x+l} {b} H{x+q:.0f} L{x+l*.1:.0f} {y+(b-y)*.56:.0f} L{x-l*.05:.0f} {y+(b-y)*.32:.0f}z', o)
        k = (b-y); d.tracé(f'M{x} {y} L{x-l*.34:.0f} {y+k*.36:.0f} L{x-l*.42:.0f} {y+k*.41:.0f} l{l*.1:.0f} {k*.03:.0f} l{l*.07:.0f} {-k*.05:.0f} l{l*.06:.0f} {k*.13:.0f} l{l*.09:.0f} {-k*.11:.0f} L{x-l*.02:.0f} {y+k*.42:.0f} L{x-l*.05:.0f} {y+k*.32:.0f}z', '#ffffff'); d.tracé(f'M{x} {y} L{x+l*.3:.0f} {y+k*.36:.0f} l{-l*.06:.0f} {k*.04:.0f} l{-l*.05:.0f} {-k*.05:.0f} l{-l*.05:.0f} {k*.12:.0f} l{-l*.08:.0f} {-k*.08:.0f} L{x-l*.05:.0f} {y+k*.32:.0f}z', s)
    for x, y, l in [(1060, 420, 420), (1560, 330, 460), (2380, 300, 480)]: pic(x, y, l, 720, '#a8c0e4', '#8aa6d4', '#dce8f8')
    pic(1960, 110, 620, 780, '#7f94bc', '#5f76a4', '#c4d6f0'); pic(1420, 380, 380, 780, '#7488b4', '#566c9c', '#bcd0ec'); pic(2460, 350, 360, 780, '#7488b4', '#566c9c', '#bcd0ec')
    d(f'<g filter="url(#brume)" opacity=".5">'); d.rond(1900, 690, 760, '#ffffff', ry=36); d('</g>'); d.r.seed(3)
    d.crete(700, 60, '#cfe0f4', 21)
    for x in range(1000, 2580, 34): h = d.r.randint(70, 130); sapin(d, x+d.r.randint(-10, 10), 760+d.r.randint(-24, 14), h, '#4a7f86', '#e8f2fc')
    # le téléphérique
    d.tracé('M1000 640 Q1500 470 2120 330', t='#3f4a68', e=4, a=.8); d.bouge('flotte', 9, 11, 1.5, 34, pivot=(1600, 462)); d.groupe(1600, 468, 1.1); d.tracé('M0 -6 V26', t='#3f4a68', e=6); d.rect(-40, 24, 80, 58, '#e0504a', 12); d.rect(-32, 34, 30, 24, '#ffd98a' if n else '#cfeaf8', 4); d.rect(3, 34, 30, 24, '#ffd98a' if n else '#cfeaf8', 4); d.rect(-40, 64, 80, 5, '#fff'); d.fin(); d.pose()
    d.crete(782, 44, '#e4eefa', 33); d.tracé('M0 850 Q700 800 1400 826 T2560 800 V880 H0z', '#ffffff')
    # le chalet
    x, y = 2060, 820; n and d.lueur(x, y-60, 330, '#ffb45c', .55); d.bouge('flotte', 7, 7, 3, 12, pivot=(x+92, y-210)); [d.rond(x+92+k*16, y-232-k*38, 16+k*8, '#ffffff', .5-.09*k) for k in range(5)]; d.pose()
    d.groupe(x, y, 1.25); d.rect(62, -160, 26, 60, '#8a7a80'); d.rect(-104, -84, 208, 90, '#a8683f'); [d.rect(-104, -84+k*15, 208, 2.5, '#7f4a2c') for k in range(6)]; d.tracé('M-104 -82 L0 -156 L104 -82z', '#b87646'); d.tracé('M-140 -66 L0 -168 L140 -66', t='#6a3f2a', e=15); d.tracé('M-146 -72 Q-140 -84 0 -186 Q140 -84 146 -72 Q132 -66 126 -78 Q0 -164 -126 -78 Q-134 -66 -146 -72z', '#ffffff')
    for a in (-78, 32): d.rect(a, -62, 46, 40, '#ffd98a' if n else '#8fc0dc', 3); d.tracé(f'M{a+23} -62 v40 M{a} -42 h46', t='#fff4e0', e=4); d.rect(a-15, -64, 13, 44, '#c0474f', 2); d.rect(a+48, -64, 13, 44, '#c0474f', 2)
    d.rect(-16, -54, 32, 60, '#6a3f2a', 4); d.rond(9, -24, 3, '#ffd98a'); d.rect(-18, -122, 36, 24, '#ffd98a' if n else '#8fc0dc', 3); d.tracé('M-120 8 Q0 -6 120 8 V24 H-120z', '#ffffff'); d.fin()
    for a, b, h in [(1180, 850, 250), (1290, 866, 190), (1770, 860, 210), (1840, 846, 150), (2330, 856, 230), (2430, 872, 300), (2530, 862, 240)]: sapin(d, a, b, h, '#2f6a68', '#f4f8ff')
    d.groupe(1560, 848, 1); d.rond(0, -24, 34, '#ffffff'); d.rond(0, -74, 25, '#ffffff'); d.rond(0, -112, 18, '#ffffff'); d.tracé('M6 -110 l26 6 l-26 4z', '#f0843a'); d.rond(-5, -117, 3, '#2a2a40'); d.rond(9, -117, 3, '#2a2a40'); d.tracé('M-18 -94 Q0 -84 18 -94 M14 -92 l8 26', t='#e0504a', e=8); d.tracé('M-24 -78 L-56 -98 M24 -78 L54 -104', t='#6a4a3a', e=4); d.rect(-14, -146, 28, 22, '#3a3a5a', 3); d.rect(-21, -128, 42, 5, '#3a3a5a', 2); d.fin()
    d.effet('chute', 0, 2560, 0, 880, '#ffffff', 90, 16, 4); return d

def foret(m):
    d = scene(65, m); n = m == 'n'; ciel(d, j=('#bfe8c8', '#e4f4c0', '#fff4cc'), n=('#04141f', '#0d3040', '#1f5a5a')); d.lueur(1780, 260, 760, '#fff6d0' if not n else '#9fe8d8', .9 if not n else .4)
    if n: d.etoiles(70, 260); lune_(d, 1780, 190, 64)
    for y, c, k, l, g in [(560, '#a4d0a0', 30, 20, 1), (610, '#7fb88a', 24, 30, 2), (660, '#5a9a74', 17, 44, 3)]:
        d.r.seed(g)
        for _ in range(k): x = d.r.randint(0, 2560); e = l*d.r.uniform(.7, 1.2); 1540 < x < 2020 and g > 1 or (d.rect(x, 0, e, y+40, c), d.tracé(f'M{x+e/2:.0f} {d.r.randint(120, 300)} l{d.r.choice([-1, 1])*e*2.6:.0f} {-e*2:.0f}', t=c, e=e*.36))
        for _ in range(26): d.rond(d.r.randint(0, 2560), d.r.randint(-40, 90-g*10), d.r.randint(70, 130), c)
        d.crete(y, 50, c, 40+g)
    if not n:
        d.defs.append('<linearGradient id="rayon" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff8d8" stop-opacity=".42"/><stop offset="1" stop-color="#fff8d8" stop-opacity="0"/></linearGradient>')
        for k, (a, l) in enumerate([(1560, 90), (1740, 130), (1980, 100)]): d.bouge('scintille', .45, 6+k*2); d(f'<path d="M{a} -20 L{a+l} -20 L{a+l*2.2-420:.0f} 760 L{a-460} 760z" fill="url(#rayon)"/>'); d.pose()
    # l'étang
    d.crete(700, 40, '#4a8a5f', 51); d.o.append(f'<ellipse cx="1740" cy="800" rx="560" ry="66" fill="{d.degrade(*(("#2f7a80", "#0f3a4c") if n else ("#bfe8e0", "#5fb0b4")), brut=True)}"/>'); reflets(d, 752, 850, '#fff4d8' if n else '#ffffff', 60, 1420, 2080, .7)
    d.r.seed(6)
    for x, y, r in [(1500, 810, 34), (1590, 836, 42), (1960, 820, 38), (2050, 796, 28)]: d.tracé(f'M{x} {y} L{x+r*.9:.0f} {y-r*.16:.0f} A{r} {r*.32:.0f} 0 1 0 {x+r*.9:.0f} {y+r*.16:.0f}z', '#5fae6a')
    for x, y in [(1590, 826), (2050, 788)]: [d.tracé(f'M{x} {y} q{a} -20 {a*1.7:.0f} -26 q{-a*.4:.0f} 20 {-a*1.7:.0f} 26z', c) for a, c in [(-15, '#ffb8d0'), (15, '#ffb8d0'), (-6, '#ffdfea'), (6, '#ffdfea')]]
    # le cerf, au bord de l'eau
    d.tracé('M2020 880 Q2060 752 2300 736 T2560 720 V880z', '#3f7f55'); d.groupe(2240, 742, 1.5, 0, -1); C, S = '#b8784a', '#8f5836'
    d.tracé('M-52 -70 L-58 -36 L-54 0 M-34 -66 L-34 -32 L-38 0', t=S, e=10); d.tracé('M46 -66 L42 -34 L46 0 M62 -72 L66 -36 L62 0', t=C, e=10); d.tracé('M-70 -96 Q-66 -118 -36 -114 H40 Q58 -120 66 -150 L88 -142 Q90 -96 70 -74 Q50 -58 0 -62 Q-60 -54 -70 -96z', C); d.tracé('M-62 -76 Q0 -56 66 -74 Q50 -58 0 -62 Q-46 -56 -62 -76z', '#f0dcc0'); d.tracé('M-68 -100 l-12 14 l14 4z', '#f0dcc0')
    d.tracé('M62 -146 L68 -176 Q82 -190 98 -176 L122 -160 Q122 -148 106 -148 L90 -140z', C); d.rond(120, -156, 5, '#3a2a2a'); d.rond(94, -170, 3.5, '#2a1a1a'); d.tracé('M70 -176 l-20 -8 l12 16z', S); d.tracé('M78 -182 Q58 -206 64 -238 M64 -206 l-18 -14 M63 -222 l16 -14 M88 -184 Q96 -210 118 -224 M98 -206 l-4 -24 M108 -216 l20 2', t='#e0c8a0', e=6); [d.rond(a, b, 3.5, '#f0dcc0') for a, b in [(-40, -98), (-22, -104), (-6, -96), (12, -104), (-30, -86)]]; d.fin()
    # premier plan : fougères et champignons
    d.r.seed(11); d.crete(840, 40, '#2a6a4a', 61)
    for x in list(range(980, 1420, 88))+list(range(2360, 2570, 70)):
        d.bouge('balance', 1.8, 5+x % 3, pivot=(x, 880)) if x % 176 < 88 else d.bouge('fixe')
        for a in range(-70, 71, 28): R = math.radians(a-90); L = 118+d.r.randint(-16, 16); X, Y = x+math.cos(R)*L, 880+math.sin(R)*L*.8; d.tracé(f'M{x} 880 Q{x+math.cos(R)*L*.5:.0f} {880+math.sin(R)*L*.75:.0f} {X:.0f} {Y+14:.0f}', t='#4fa060', e=4); [d.tracé(f'M{x+math.cos(R)*L*u:.0f} {880+math.sin(R)*L*.86*u:.0f} l{16*(1.2-u):.0f} {-10*(1.2-u):.0f} M{x+math.cos(R)*L*u:.0f} {880+math.sin(R)*L*.86*u:.0f} l{-16*(1.2-u):.0f} {-10*(1.2-u):.0f}', t='#5fb870', e=6) for u in (.3, .45, .6, .75, .9)]
        d.pose()
    for x, y, e in [(1450, 866, 1.1), (1500, 874, .8), (2330, 850, .9)]: d.groupe(x, y, e); d.tracé('M-9 0 Q-6 -30 -8 -42 H8 Q6 -30 9 0z', '#fff0dc'); d.tracé('M-40 -36 Q-34 -82 0 -84 Q34 -82 40 -36 Q0 -26 -40 -36z', '#e0504a'); [d.rond(a, b, r, '#fff4ec') for a, b, r in [(-18, -56, 6), (4, -68, 7), (22, -50, 5)]]; d.fin()
    d.effet('montee', 1050, 2500, 420, 860, '#fff08a' if n else '#fffbe0', 44 if n else 16, 10, 5 if n else 3); return d

def ballons(m):
    d = scene(66, m); n = m == 'n'; ciel(d, j=('#5fa8e8', '#b8d8f0', '#ffe0b8', '#ffc894'), n=('#080a28', '#24245e', '#6a3f80', '#c0647a'))
    if n: nuit(d, 420, 200); lune_(d, 1180, 180)
    else: soleil(d, 1180, 330, 74)
    nuages(d, [(400, 150, 1.2), (1500, 110, .9), (2420, 220, 1.1)], *(('#c0a0e0', .3) if n else ('#fff', .8)))
    d.crete(600, 60, '#e8b8a0', 8)
    def mesa(x, y, l, b, c):
        d.tracé(f'M{x-l*.62:.0f} {b} L{x-l*.5:.0f} {y+40} L{x-l*.46:.0f} {y} H{x+l*.44:.0f} L{x+l*.5:.0f} {y+46} L{x+l*.64:.0f} {b}z', c[0])
        for k in range(3): d.tracé(f'M{x-l*(.47+.04*k):.0f} {y+26+k*44} H{x+l*(.46+.04*k):.0f} l4 13 H{x-l*(.48+.04*k):.0f}z', c[1], a=.7)
        d.tracé(f'M{x+l*.2:.0f} {y} H{x+l*.44:.0f} L{x+l*.5:.0f} {y+46} L{x+l*.64:.0f} {b} H{x+l*.3:.0f}z', '#6a2f4a', a=.22)
    for x, y, l in [(1240, 500, 240), (1640, 470, 200), (2140, 440, 300), (2500, 500, 220)]: mesa(x, y, l, 720, ('#dc9470', '#eab088'))
    d.crete(690, 50, '#d9805a', 14); mesa(1420, 560, 230, 800, ('#c86a48', '#e08e62')); mesa(2380, 540, 340, 800, ('#c86a48', '#e08e62'))
    d.crete(770, 60, '#b85a42', 22); d.tracé('M1180 880 Q1500 800 1760 812 T2200 780 Q2060 830 1980 880z', '#7fc0c8' if not n else '#8a9ad0'); d.crete(850, 26, '#8f4038', 31)
    for x, y, h in [(1300, 850, 110), (2280, 856, 140), (2480, 866, 90)]: d.tracé(f'M{x} {y} V{y-h} M{x} {y-h*.4:.0f} h-30 v{-h*.34:.0f} M{x} {y-h*.28:.0f} h30 v{-h*.4:.0f}', t='#4f8a5a', e=17); d.tracé(f'M{x-3} {y-6} V{y-h+4}', t='#7fb87a', e=3)
    def ballon(x, y, e, cs, p, dx):
        d.bouge('flotte', 16*e+6, p, 1.6, dx, pivot=(x, y+90*e)); n and d.lueur(x, y+20*e, 230*e, '#ffb45c', .5); d.groupe(x, y, e)
        N = len(cs); R = 118; d.lum |= set(cs) | {'#fff4e4'}; d.tracé(f'M{-R} -10 A{R} {R} 0 0 1 {R} -10 Q{R-6} 62 30 146 H-30 Q{-R+6} 62 {-R} -10z', cs[0])
        for i, c in enumerate(cs[1:], 1): a = R*math.cos(math.pi*i/(2*N-1)*1.0); d.tracé(f'M{-a:.0f} -10 A{a:.0f} {R} 0 0 1 {a:.0f} -10 Q{a*.95:.0f} 62 {a*.25:.0f} 146 H{-a*.25:.0f} Q{-a*.95:.0f} 62 {-a:.0f} -10z', c)
        d.tracé(f'M{-R} -14 Q0 26 {R} -14 L{R-3} 14 Q0 56 {-R+3} 14z', '#fff4e4', a=.9); [d.tracé(f'M{k*36-10} {16-abs(k)*7} l10 -13 l10 13 l-10 13z', cs[0]) for k in (-2, -1, 0, 1, 2)]; d.rond(-50, -62, 30, '#ffffff', .22, ry=44)
        if n: d.tracé('M-22 146 Q0 40 22 146z', '#ffd98a', a=.75)
        d.tracé('M-28 146 L-20 186 M28 146 L20 186', t='#5a3a34', e=3); d.rect(-23, 184, 46, 34, '#a8703f', 6); d.rect(-27, 180, 54, 8, '#7a4a2c', 4); d.rond(-8, 172, 8, '#ffd0a8'); d.rond(10, 170, 8, '#e0a47a'); d.fin(); d.pose()
    ballon(2360, 150, .46, ['#5fb0a0', '#ffd98a', '#5fb0a0', '#ffd98a'], 9, 14); ballon(1420, 300, .42, ['#f07a8a', '#fff0dc', '#f07a8a', '#fff0dc'], 10, 16); ballon(1640, 190, .74, ['#3f7fc0', '#ffd23f', '#3f7fc0', '#ffd23f'], 11, 22); ballon(2000, 270, 1.35, ['#e0484a', '#ff9d4a', '#ffd23f', '#e0484a', '#ff9d4a'], 13, 20); ballon(2430, 470, .8, ['#8a5fc0', '#ffb8d0', '#8a5fc0', '#ffb8d0'], 10, 18)
    return d

def abysses(m):
    d = scene(71, m, False); n = m == 'n'; ciel(d, j=('#7fe4e8', '#2fb0d0', '#1470a8', '#0c3f7a'), n=('#0a3a6a', '#08234f', '#071238', '#040820'))
    d.lueur(1700, -60, 900, '#d8fff4' if not n else '#4fb8e0', .7 if not n else .4)
    for k, (a, l) in enumerate([(1180, 100), (1460, 150), (1800, 120), (2120, 160)]): d.bouge('scintille', .25, 7+k*1.7); d.tracé(f'M{a} -20 h{l} L{a+l*2.2-260:.0f} 800 H{a-330}z', '#dffcff', a=.17 if not n else .08); d.pose()
    d.crete(640, 150, '#1f6fa4' if not n else '#0b2a5c', 3); d.crete(730, 110, '#17588c' if not n else '#081f49', 5)
    # la baleine
    d.bouge('flotte', 18, 14, 2, 46, pivot=(1780, 330)); d.groupe(1780, 330, 1.55); A, B = ('#2f6fb4', '#1f4f8c') if not n else ('#3a62b0', '#21407c')
    d.tracé('M208 -14 Q262 -20 292 -76 Q322 -70 330 -104 Q292 -118 268 -84 Q236 -116 200 -96 Q216 -66 244 -60 Q232 -36 196 -30z', A); d.tracé('M-250 6 Q-246 -78 -130 -92 Q20 -102 120 -50 Q180 -26 224 -34 L230 -10 Q160 30 90 56 Q-40 96 -160 72 Q-244 54 -250 6z', A); d.tracé('M-248 20 Q-150 38 -60 26 Q30 30 104 50 Q-40 96 -160 72 Q-234 58 -248 20z', '#d9ecf4' if not n else '#a8c4e8')
    for k in range(6): d.tracé(f'M{-226+k*20} {36+k*3} Q{-140+k*24} {58+k*3} {-20+k*18} {46+k*2}', t='#9fc4dc' if not n else '#7a9ccc', e=3)
    d.tracé('M-96 44 Q-80 116 -10 128 Q-8 82 -34 42z', B); d.rond(-176, 4, 8, '#0c1a34'); d.rond(-178, 1, 2.5, '#ffffff'); d.tracé('M-248 16 Q-206 26 -186 20', t=B, e=4); d.tracé('M60 -76 Q88 -104 118 -96 Q108 -76 112 -54z', B); [d.rond(a, b, r, '#8fc4e8', .45) for a, b, r in [(-100, -66, 7), (-60, -72, 5), (-20, -64, 8), (30, -56, 5), (80, -36, 6)]]; d.fin(); d.pose()
    # les méduses
    def meduse(x, y, e, c, c2, p):
        d.bouge('flotte', 26*e+8, p, 2.5, 14, pivot=(x, y)); d.lueur(x, y, 170*e, c, .55); d.groupe(x, y, e)
        for k in range(7): a = -54+k*18; d.tracé(f'M{a} 20 q{14 if k%2 else -14} 44 0 88 t{8 if k%2 else -8} {70+k%3*30}', t=c2, e=4, a=.7)
        for a in (-20, 6, 28): d.tracé(f'M{a} 20 q-22 40 4 76 q22 34 -6 70', t='#ffffff', e=9, a=.35)
        d.tracé('M-76 22 Q-78 -74 0 -78 Q78 -74 76 22 q-13 14 -26 0 q-12 14 -25 0 q-13 14 -25 0 q-13 14 -25 0 q-12 14 -25 0 q-13 14 -24 0z', c, a=.88); d.tracé('M-50 0 Q-46 -50 0 -54 Q46 -50 50 0', t='#ffffff', e=5, a=.4); d.rond(-28, -42, 11, '#ffffff', .5, ry=17); d.fin(); d.pose()
    meduse(1270, 260, .8, '#ff8fc8', '#ffc4e4', 7); meduse(2340, 210, 1.05, '#b58bff', '#dcc8ff', 9); meduse(1480, 540, .55, '#7ff0e0', '#c8fff4', 6); meduse(2180, 560, .5, '#ffb48a', '#ffdcc4', 8)
    # un banc de poissons
    d.r.seed(4); d.bouge('derive', 20)
    for _ in range(22): d.groupe(1000+d.r.randint(0, 330), 610+d.r.randint(-60, 60), d.r.uniform(.5, .85)); d.tracé('M26 0 Q0 -17 -22 0 L-38 -12 V12 L-22 0 Q0 17 26 0z', d.r.choice(['#ffd25c', '#ffb03f', '#ffe48a'])); d.rond(13, -3, 2.6, '#1a2a44'); d.fin()
    d.pose()
    # le récif
    S = '#0f3f70' if not n else '#06142f'; d.crete(806, 50, S, 9); d.r.seed(8)
    for i, x in enumerate(range(1090, 2560, 118)):
        c = ['#ff7a8a', '#ff9d5c', '#c08aff', '#ffd25c', '#5fe0c0'][i % 5]; y = 850; g = i % 3
        if g == 0:
            for a in (-44, -22, 0, 24, 46): R = math.radians(a-90); X, Y = x+math.cos(R)*92, y+math.sin(R)*110; d.tracé(f'M{x} {y} Q{x+a*.3:.0f} {y-50} {X:.0f} {Y:.0f} M{x+a*.6:.0f} {y-58} l{12 if a >= 0 else -12} -34', t=c, e=13); d.rond(X, Y, 9, '#fff', .3)
        elif g == 1:
            for k in range(4): X = x-46+k*30; d.bouge('balance', 5, 5+k*.7, pivot=(X, y+20)); d.tracé(f'M{X} {y+20} q-26 -56 0 -104 q24 -46 2 -{70+d.r.randint(0, 60)}', t='#2fa07a' if not n else '#1f8a78', e=15); d.pose()
        else: d.rond(x, y, 58, c, ry=46); [d.tracé(f'M{x-46+k*16} {y-8} q8 -16 16 0', t='#ffffff', e=4, a=.4) for k in range(6)]; d.rond(x+56, y+14, 32, c, .85, ry=26)
    d.crete(858, 24, '#d9c49a' if not n else '#1c2c5a', 12); n and [d.lueur(x, 850, 90, c, .4) for x, c in [(1090, '#ff7a8a'), (1440, '#ffd25c'), (1800, '#c08aff'), (2150, '#ff7a8a'), (2500, '#ffd25c')]]
    d.effet('montee', 1100, 2520, 60, 860, '#dffcff', 46, 13, 6); return d

def aurore(m):
    d = scene(72, m, False); n = m == 'n'; ciel(d, j=('#8f9ae8', '#e0a8d8', '#ffc8b8', '#ffe8cc'), n=('#03061c', '#0a1c40', '#123f5c', '#1f6a6a')); d.etoiles(260 if n else 40, 520); d.effet('etoiles', 80 if n else 14, 460, 0); n and d.effet('filante', 1200, 2200, 40, 200); d.r.seed(5)
    for k, (y, h, cs, a) in enumerate([(330, 300, ('#8a5cff', '#5cf0c0'), .62), (400, 340, ('#4fd8ff', '#6cffb0'), .72), (290, 240, ('#ff7ad0', '#8fa0ff'), .5)]):
        P = [(x, y+70*math.sin(x/240+k*1.9)+34*math.sin(x/95+k)) for x in range(700, 2620, 24)]; i = f'au{k}'
        d.defs.append(f'<linearGradient id="{i}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{cs[0]}" stop-opacity="0"/><stop offset=".55" stop-color="{cs[0]}" stop-opacity=".5"/><stop offset=".9" stop-color="{cs[1]}" stop-opacity=".95"/><stop offset="1" stop-color="{cs[1]}" stop-opacity="0"/></linearGradient>')
        d.bouge('flotte', 14, 13+k*4, .8, 60, pivot=(1700, y)); d(f'<g opacity="{a if n else a*.5}">'); d('<g filter="url(#flou)">')
        for x, yy in P: H = h*(.65+.35*math.sin(x/61+k*2)); d(f'<rect x="{x}" y="{yy-H:.0f}" width="26" height="{H:.0f}" fill="url(#{i})" opacity="{min(1, (x-690)/300, (2620-x)/160):.2f}"/>')
        d('</g></g>'); d.pose()
    d.bouge('fixe'); C = ('#1a3558', '#10264a', '#0a1a38', '#060f26') if n else ('#a8a4d8', '#8a90cc', '#6f82bc', '#4f6a9c')
    d.tracé('M900 640 L1180 480 L1300 550 L1480 410 L1640 540 L1790 470 L1960 580 L2160 390 L2330 520 L2440 460 L2560 540 V700 H900z', C[0]); d.tracé('M1480 410 l-60 47 l34 8 l22 -20 l26 26 l34 -4z M2160 390 l-66 56 l38 6 l26 -22 l30 26 l30 -10z M1180 480 l-50 29 l30 6 l24 -14 l34 16z', '#dff4ff' if n else '#fff8fc', a=.8); d.crete(620, 40, C[1], 17)
    for i in range(70): x = d.r.randint(1000, 2560); sapin(d, x, 652+d.r.randint(-8, 10), d.r.randint(44, 90), C[2])
    # le lac gelé
    d.o.append(f'<rect y="650" width="2560" height="230" fill="{d.degrade(*(("#1f7a78", "#123f5c", "#0a1c40") if n else ("#f4d0dc", "#c4b8e8", "#9fb0e4")), brut=True)}"/>'); n and [d.lueur(x, 700, 300, c, .4) for x, c in [(1500, '#6cffb0'), (1900, '#4fd8ff'), (2300, '#8a5cff')]]
    for a in ['M1000 760 L1240 720 L1420 770 L1700 730', 'M1240 720 L1300 670', 'M1700 730 L1880 790 L2240 740 L2560 780', 'M1880 790 L1820 860']: d.tracé(a, t='#e4fbff', e=3, a=.4)
    d.pose(); reflets(d, 664, 860, '#9fffd8' if n else '#ffffff', 90, 900, 2560, .5); d.bouge('fixe'); d.tracé('M1720 880 Q1900 772 2180 762 T2560 740 V880z', '#d4ecf8' if n else '#fffafc'); d.tracé('M1720 880 Q1900 790 2180 786 T2560 770 V880z', '#a4c8e4' if n else '#ecdff0', a=.7)
    # l'igloo et le renard
    d.lueur(2130, 740, 260, '#ffb45c', .7 if n else .2); d.groupe(2130, 800, 1.3); I = '#e4f4ff' if n else '#ffffff'; d.tracé('M-130 0 A130 118 0 0 1 130 0z', I); [d.tracé(p, t='#9fc0dc', e=3) for p in ['M-122 -40 Q0 -54 122 -40', 'M-96 -80 Q0 -94 96 -80', 'M-60 0 V-46 M10 -50 V-86 M-50 -50 V-86 M60 -48 V-86 M-96 0 V-42 M96 -4 V-42 M36 -118 V-88 M-24 -118 V-88']]; d.tracé('M-52 6 V-34 A52 50 0 0 1 52 -34 V6z', I); d.tracé('M-52 6 V-34 A52 50 0 0 1 52 -34 V6', t='#9fc0dc', e=4); d.tracé('M-34 6 V-30 A34 34 0 0 1 34 -30 V6z', '#ffb45c' if n else '#7a86b4'); n and d.tracé('M-20 6 V-24 A20 22 0 0 1 20 -24 V6z', '#fff0c0'); d.fin()
    d.groupe(1860, 838, 1.05); d.tracé('M-44 0 Q-54 -50 -14 -66 Q30 -70 34 -20 L36 0z', '#f2843a'); d.tracé('M-40 -4 Q-98 0 -104 -44 Q-102 -70 -84 -76 Q-88 -40 -48 -34z', '#f2843a'); d.tracé('M-104 -44 Q-102 -70 -84 -76 Q-88 -58 -80 -46z', '#fff4e8'); d.tracé('M4 -62 Q0 -98 26 -108 L30 -132 L46 -112 L62 -134 L66 -106 Q82 -92 92 -76 Q66 -60 40 -60z', '#f2843a'); d.tracé('M92 -76 Q66 -60 40 -60 Q46 -78 66 -80z', '#fff4e8'); d.rond(91, -77, 5, '#22223a'); d.rond(58, -92, 4, '#22223a'); d.tracé('M20 -46 Q34 -34 30 -4', t='#fff4e8', e=9); d.tracé('M12 0 h14 M28 0 h12', t='#3a2a34', e=8); d.fin()
    for a, b, h in [(2420, 830, 250), (2510, 846, 310), (1300, 890, 200), (1200, 900, 270)]: sapin(d, a, b, h, '#0d3a44' if n else '#4a7a94', '#c4f0ec' if n else '#ffffff')
    d.pose(); d.effet('chute', 0, 2560, 0, 880, '#ffffff', 34, 20, 3); return d

def lanternes(m):
    d = scene(73, m, False); n = m == 'n'; ciel(d, j=('#6a62c0', '#c878b0', '#ff9f8a', '#ffd49a'), n=('#070824', '#1c1650', '#4a2468', '#8a3f6a')); d.etoiles(260 if n else 50, 460); d.effet('etoiles', 70 if n else 16, 420, 0)
    if n: d.lueur(1330, 200, 420, '#ffe8c0', .55); d.rond(1330, 200, 96, '#fff0d0'); [d.rond(1330+a, 200+b, r, '#ecd4a8', .6) for a, b, r in [(-30, -24, 20), (34, 16, 26), (-8, 50, 14)]]
    else: d.lueur(1330, 520, 560, '#ffe4a0', .95); d.rond(1330, 520, 90, '#fff2cc')
    M = ('#3a2a6a', '#2a1f58', '#1c1644') if n else ('#a8649c', '#8a5090', '#6a407c'); d.r.seed(2)
    for (y, c, pics) in [(620, M[0], [(1080, 190), (1300, 150), (1560, 250), (1780, 170), (2060, 280), (2330, 190), (2520, 240)]), (640, M[1], [(1180, 120), (1440, 150), (1700, 110), (1940, 170), (2220, 130), (2460, 180)])]:
        for x, h in pics: l = h*.62; d.tracé(f'M{x-l:.0f} {y+20} Q{x-l*.62:.0f} {y-h*.5:.0f} {x-l*.3:.0f} {y-h*.86:.0f} Q{x} {y-h*1.12:.0f} {x+l*.3:.0f} {y-h*.84:.0f} Q{x+l*.66:.0f} {y-h*.44:.0f} {x+l:.0f} {y+20}z', c)
        d(f'<g filter="url(#brume)" opacity=".55">'); d.rond(1800, y+6, 820, '#ff9fc0' if n else '#ffe0c8', ry=22); d('</g>')
    d.o.append(f'<rect y="640" width="2560" height="240" fill="{d.degrade(*(("#5a2f68", "#2a1a54", "#0f0c30") if n else ("#f0a08c", "#a05a98", "#54408c")), brut=True)}"/>'); reflets(d, 650, 870, '#ffc46a', 150, 900, 2560, .8)
    # le pavillon et son ponton
    d.groupe(2210, 716, 1.2); N = '#1a1236' if n else '#3a2456'; R = '#c8484a'; d.lueur(0, -80, 260, '#ffb45c', .8); d.rect(-150, 0, 420, 15, N, 3); [d.rect(x, 12, 11, 70, N) for x in (-130, -50, 40, 120, 210)]
    d.rect(-92, -120, 184, 120, '#ffcf7a'); [d.rect(-92+k*36-3, -120, 7, 120, R) for k in range(6)]; [d.rect(-92, y, 184, 4, R) for y in (-86, -44)]; d.tracé('M-14 0 V-80 H22 V0z', '#fff0c8')
    for y, l in [(-118, 1), (-196, .66)]: d.tracé(f'M{-170*l:.0f} {y+4} Q{-110*l:.0f} {y-8} {-78*l:.0f} {y-52} H{78*l:.0f} Q{110*l:.0f} {y-8} {170*l:.0f} {y+4} q-4 -14 2 -24 Q{104*l:.0f} {y+12} 0 {y+12} Q{-104*l:.0f} {y+12} {-172*l:.0f} {y-20} q6 10 2 24z', N); y == -118 and d.rect(-50, -196, 100, 30, '#ffcf7a')
    d.tracé('M0 -248 V-280', t='#e0b04a', e=7); d.rond(0, -284, 8, '#e0b04a')
    for x in (-128, 128): d.bouge('balance', 6, 4, pivot=(x, -112)); d.lueur(x, -84, 60, '#ff7a4a', .8); d.tracé(f'M{x} -112 v12', t=N, e=3); d.rond(x, -84, 15, '#ff6a4a', ry=18); d.tracé(f'M{x} -66 v16', t='#ffd25c', e=4); d.pose()
    d.fin()
    # la barque
    d.bouge('flotte', 5, 5.5, 2, 24, pivot=(1560, 790)); d.lueur(1500, 760, 130, '#ffb45c', .7); d.groupe(1560, 790, 1.25); d.tracé('M-150 -30 Q-120 26 -80 28 H80 Q124 24 152 -34 Q80 -8 0 -8 Q-90 -8 -150 -30z', N); d.tracé('M-150 -30 Q-90 -8 0 -8 Q80 -8 152 -34', t='#7a4a5a', e=6); d.tracé('M20 -10 Q16 -62 40 -66 Q66 -64 62 -10z', '#4f3a78'); d.rond(42, -82, 17, '#ffd0a8'); d.tracé('M10 -86 L42 -112 L74 -86z', '#e0b878'); d.tracé('M26 -52 L-6 -34', t='#4f3a78', e=11); d.tracé('M88 -98 L30 44', t='#7a4a5a', e=6); d.rect(-62, -52, 28, 36, '#ffcf7a', 7); d.rect(-56, -58, 16, 7, '#e0704a', 2); d.fin(); d.pose()
    # les lanternes qui montent
    d.r.seed(21); L = [(1150, 420, .5), (1230, 130, .42), (1440, 330, .62), (1540, 90, .5), (1620, 460, .4), (1690, 230, .8), (1850, 120, .55), (1900, 390, 1.05), (2050, 230, .7), (2160, 80, .5), (2270, 330, .85), (2400, 160, .7), (2480, 420, .55), (2010, 500, .42), (960, 260, .36), (1340, 520, .34)]
    for z in range(8):
        x0, y0 = L[z][:2]; d.bouge('flotte', 14+z*2, 8+z*1.3, 2.5, 18+z*3)
        for x, y, e in L[z::8]: d.lueur(x, y+10*e, 150*e, '#ffa04a', .7); d.groupe(x, y, e, d.r.randint(-7, 7)); d.tracé('M-44 60 Q-66 -20 -50 -56 Q0 -84 50 -56 Q66 -20 44 60z', d.degrade('#ff8a4a', '#ffb45c', '#ffe08a')); d.tracé('M-16 58 Q-28 -20 -18 -68 M16 58 Q28 -20 18 -68', t='#e0683a', e=3, a=.6); d.rond(0, 58, 44, '#fff0b8', ry=9); d.rond(0, 40, 22, '#fffbe0', .8, ry=26); d.fin()
        d.pose()
    d.effet('montee', 1000, 2540, 40, 640, '#ffc46a', 40, 26, 6)
    for x, h, k in [(2440, 190, 0), (2486, 240, 1), (2530, 170, 0), (1080, 130, 1), (1120, 170, 0)]: d.bouge('balance', 1.6, 5+k, pivot=(x, 890)); d.tracé(f'M{x} 890 Q{x-8} {890-h//2} {x+12} {890-h} M{x} 890 Q{x+26} {890-h//2} {x+52} {890-h*.7:.0f} M{x} 890 Q{x-26} {890-h//2} {x-46} {890-h*.62:.0f}', t=N, e=6); d.tracé(f'M{x+12} {890-h} l6 -42', t='#8a5a4a', e=14); d.pose()
    return d

MONDES = dict(paris=paris, tokyo=tokyo, newyork=newyork, montagne=montagne, foret=foret, ballons=ballons, abysses=abysses, aurore=aurore, lanternes=lanternes)
if __name__ == '__main__':
    import os, sys
    for nom, f in MONDES.items():
        for m in 'jn': f(m).sauver(os.path.join(sys.argv[1], f'fond_{nom}_{m}'))
