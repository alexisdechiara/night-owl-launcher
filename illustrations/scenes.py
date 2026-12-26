"""Les autres soirées Lundiz (2560 x 880), chacune dans l'esprit d'un jeu souvent joué le lundi.
Dessins originaux : aucun logo ni personnage de jeu. Usage : python scenes.py dossier"""
import math, random, os, re, sys

TEMPS = 880  # hauteur d'une case de la planche

class Dessin:
    """Un fond et ses calques mobiles. m vaut j, s ou n (jour, soir, nuit) ; teinte change les couleurs sauf celles de lum."""
    def __init__(s, graine, m='n', teinte=None, lum=()):
        s.o = s.base = []; s.r = random.Random(graine); s.n = 0; s.m = m; s.teinte = teinte; s.lum = set(lum)
        s.defs = []; s.pile = []; s.calques = []; s.lignes = []
    def couleur(s, x):
        if not s.teinte: return x
        def f(m):
            c = m.group(0)
            if c in s.lum: return c
            c = c[1:]; c = ''.join(k*2 for k in c) if len(c) == 3 else c
            return '#%02x%02x%02x' % tuple(max(0, min(255, round(v))) for v in s.teinte(*(int(c[i:i+2], 16) for i in (0, 2, 4))))
        return re.sub(r'(?<!\()#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{3})\b', f, x)
    def __call__(s, x): s.o.append(s.couleur(x))
    def bouge(s, genre, *p, pivot=None):
        """Ouvre un calque mobile, dessiné par-dessus le fond et les calques d'avant. Voir Tableau.java pour les genres."""
        t = ''
        if pivot:
            X, Y = pivot
            for x, y, e, r, mx in reversed(s.pile): X, Y = X*e*mx, Y*e; a = math.radians(r); X, Y = x+X*math.cos(a)-Y*math.sin(a), y+X*math.sin(a)+Y*math.cos(a)
            t = f'{X:.1f};{Y:.1f}'
        s.lignes.append(f'S;{len(s.calques)};{t or ";"};{genre}' + ''.join(f';{v}' for v in p)); s.o = []; s.calques.append(s.o); s.prof = len(s.pile)
        for x, y, e, r, mx in s.pile: s.o.append(f'<g transform="translate({x} {y}) rotate({r}) scale({e*mx} {e})">')
    def pose(s): s.o.append('</g>'*s.prof); s.o = s.base
    def effet(s, genre, *p): s.lignes.append(f'E;{genre}' + ''.join(f';{v}' for v in p))
    def degrade(s, *c, x2=0, y2=1, brut=False):
        s.n += 1; i = f'd{s.n}'
        s.defs.append('<linearGradient id="%s" x1="0" y1="0" x2="%s" y2="%s">%s</linearGradient>' % (i, x2, y2, ''.join(f'<stop offset="{a/(len(c)-1):.3f}" stop-color="{k}"/>' for a, k in enumerate(map(s.couleur, c) if not brut else c))))
        return f'url(#{i})'
    def lueur(s, x, y, r, c, a=.8):
        s.n += 1; i = f'l{s.n}'
        s.defs.append(f'<radialGradient id="{i}"><stop offset="0" stop-color="{c}" stop-opacity="{a}"/><stop offset=".45" stop-color="{c}" stop-opacity="{a*.35:.2f}"/><stop offset="1" stop-color="{c}" stop-opacity="0"/></radialGradient>'); s.o.append(f'<circle cx="{x}" cy="{y}" r="{r}" fill="url(#{i})"/>')
    def rect(s, x, y, l, h, c, r=0, a=1): s(f'<rect x="{x:.1f}" y="{y:.1f}" width="{l:.1f}" height="{h:.1f}" rx="{r}" fill="{c}" opacity="{a}"/>')
    def rond(s, x, y, r, c, a=1, ry=None): s(f'<ellipse cx="{x:.1f}" cy="{y:.1f}" rx="{r}" ry="{ry or r}" fill="{c}" opacity="{a}"/>')
    def tracé(s, d, c='none', t=None, e=0, a=1, plus=''): s(f'<path d="{d}" fill="{c}" opacity="{a}"' + (f' stroke="{t}" stroke-width="{e}" stroke-linecap="round" stroke-linejoin="round"' if t else '') + f' {plus}/>')
    def groupe(s, x, y, e=1, r=0, mx=1): s.pile.append((x, y, e, r, mx)); s(f'<g transform="translate({x} {y}) rotate({r}) scale({e*mx} {e})">')
    def fin(s): s.pile.pop(); s('</g>')
    def etoiles(s, n, h, x0=0):
        for _ in range(n): s.rond(s.r.randint(x0, 2560), s.r.randint(0, h), s.r.choice([1.5, 2, 2, 3]), '#fff', round(s.r.uniform(.25, .95), 2))
    def crete(s, y, amp, c, graine, pas=40, a=1):
        q = random.Random(graine); f = [(q.uniform(.0012, .005), q.uniform(0, 6), q.uniform(.3, 1)) for _ in range(4)]
        s.tracé('M0 880 ' + ' '.join(f'L{x} {y + amp*sum(k*math.sin(w*x+p) for w, p, k in f)/2:.0f}' for x in range(0, 2600, pas)) + ' L2560 880z', c, a=a)
    def nuage(s, x, y, e, c='#fff', a=.85):
        s.groupe(x, y, e); s(f'<g fill="{c}" opacity="{a}"><circle cx="-38" cy="8" r="24"/><circle r="36"/><circle cx="42" cy="10" r="26"/><rect x="-62" y="8" width="130" height="28" rx="14"/></g>'); s.fin()
    def sauver(s, f):
        """Une planche : le fond en haut puis un calque transparent par case, et la liste des mouvements à côté."""
        cases = [s.base]+s.calques; h = TEMPS*len(cases)
        filtres = '<filter id="flou" x="-1" y="-1" width="3" height="3"><feGaussianBlur stdDeviation="14"/></filter><filter id="brume" x="-1" y="-1" width="3" height="3"><feGaussianBlur stdDeviation="40"/></filter>'
        open(f+'.svg', 'w', encoding='utf-8').write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 2560 {h}" width="2560" height="{h}"><defs>{filtres}' + ''.join(s.defs) + '</defs>'
            + ''.join(f'<svg x="0" y="{TEMPS*k}" width="2560" height="{TEMPS}" viewBox="0 0 2560 {TEMPS}" overflow="hidden">' + '\n'.join(o) + '</svg>' for k, o in enumerate(cases)) + '</svg>')
        open(f+'.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(s.lignes)+'\n')

def boule(d, x, y, c, e=1, r=0, regard=1):
    """Petit personnage rond de jeu de société."""
    d.groupe(x, y, e, r); d.rond(-17, -2, 14, '#241038', ry=10); d.rond(17, -2, 14, '#241038', ry=10); d.rect(-38, -88, 76, 86, c, 36); d.rond(-16, -70, 12, '#fff', .28, ry=8)
    d.rect(-20 if regard > 0 else -30, -68, 50, 33, '#fff', 16)
    for k in (-3, 15) if regard > 0 else (-15, 3): d.rond(k, -51, 6, '#1d0b33')
    d.tracé('M-6 -26 q10 11 20 0', t='#1d0b33', e=4.5); d.fin()

def vers():
    d = Dessin(3); d.rect(0, 0, 2560, 880, d.degrade('#1b1d52', '#7a3a86', '#f0785a', '#ffc97a')); d.etoiles(60, 260); d.lueur(1900, 560, 620, '#ffe9a8', .9); d.rond(1900, 560, 92, '#fff3cf')
    d.crete(560, 60, '#a84f74', 5); d.crete(640, 50, '#6b3269', 8)
    for x, y, e in [(1330, 170, 1.2), (2250, 235, 1.1), (1760, 110, .7), (620, 220, 1)]: d.bouge('flotte', 3, 11, 0, 36); d.nuage(x, y, e, '#ffd9c2', .55); d.pose()
    def ile(p, dessous):
        t = d.degrade('#a3562f', '#4e2130'); d.tracé(p + dessous, t); d.tracé(p, t='#2f6b2c', e=30); d.tracé(p, t='#86d04a', e=16)
    ile('M1180 600 q90 -70 200 -40 t190 -10 q50 0 66 30', ' q-10 190 -60 330 h-330 q-60 -170 -66 -310z')
    ile('M1770 700 q60 -80 170 -60 q90 -6 130 -80 q70 -100 190 -70 q120 0 330 40', ' v400 h-800 q-40 -130 -20 -230z')
    for x, y, r in [(1300, 720, 26), (1500, 690, 18), (2130, 700, 34), (2330, 640, 22), (2010, 780, 20), (2450, 740, 28)]: d.rond(x, y, r, '#3a1826', .45); d.rond(x-r*.2, y-r*.25, r*.6, '#c07a4a', .35)
    d.tracé('M2222 640 h70 M2232 628 a14 14 0 1 0 -8 18 M2286 632 a14 14 0 1 1 4 18', t='#f3e3cf', e=13, a=.8)
    def ver(x, y, mx, chapeau, arme=None, e=1.25):
        d.groupe(x, y, e, 0, mx); d.bouge('balance', 3, 3.2, pivot=(-20, 0)); d.tracé('M-62 -20 Q-20 -4 -4 -30 Q8 -58 8 -88', t='#9c4660', e=52); d.tracé('M-62 -22 Q-20 -6 -4 -32 Q8 -60 8 -90', t='#f59aa5', e=44); d.tracé('M-58 -32 Q-26 -20 -12 -42', t='#ffc8c8', e=9, a=.8)
        d.rond(14, -100, 33, '#f59aa5'); d.rond(22, -108, 13, '#fff', ry=17); d.rond(44, -106, 11, '#fff', ry=16); d.rond(27, -106, 5.5, '#25102a'); d.rond(47, -104, 5, '#25102a')
        d.tracé('M10 -132 l22 8 M56 -128 l-14 6', t='#6d2b45', e=6); d.tracé('M20 -80 q14 10 26 -2', t='#6d2b45', e=5)
        if chapeau == 'casque': d.tracé('M-22 -112 q2 -48 40 -48 t42 40 l4 10 q-46 -14 -86 -2z', '#54733a', '#33491f', 5)
        if chapeau == 'bandeau': d.tracé('M-20 -114 q34 -18 74 -10 l0 14 q-40 -6 -74 10z', '#e0344b'); d.tracé('M-18 -108 l-34 -14 M-18 -104 l-34 8', t='#e0344b', e=9)
        if chapeau == 'couronne': d.tracé('M-14 -126 l-6 -40 20 18 14 -26 16 26 20 -18 -6 40z', '#ffd257', '#b57b14', 4)
        if arme == 'bazooka': d.groupe(34, -58, 1, -24); d.rect(-52, -15, 124, 30, '#46603a', 8); d.rect(66, -21, 18, 42, '#2d3f26', 5); d.rect(-60, -19, 14, 38, '#2d3f26', 5); d.rect(-6, 12, 14, 28, '#2d3f26', 4); d.fin()
        if arme == 'mouton': d.groupe(92, -26); [d.rond(a, b, 22, '#fffaf0') for a, b in [(-20, 0), (0, -10), (20, 0), (0, 8)]]; d.rond(38, -6, 14, '#3b2a35'); d.rond(42, -9, 3.5, '#fff'); d.rect(-18, 20, 7, 18, '#3b2a35', 3); d.rect(12, 20, 7, 18, '#3b2a35', 3); d.fin()
        d.pose(); d.fin()
    ver(1390, 566, 1, 'casque', 'bazooka'); ver(2110, 556, -1, 'bandeau'); ver(2400, 506, -1, 'couronne', 'mouton'); ver(1880, 652, 1, None)
    d.tracé('M1530 440 Q1760 190 1990 330', t='#fff', e=7, a=.75, plus='stroke-dasharray="2 24"')
    d.groupe(2010, 342, 1.2, 38); d.bouge('flotte', 9, 1.6, 3, 9); d.rect(-34, -11, 54, 22, '#e9e4ef', 7); d.tracé('M20 -11 q26 4 28 11 q-2 7 -28 11z', '#e0344b'); d.tracé('M-34 -11 l-16 -12 v46 l16 -12z', '#6a6f86'); d.tracé('M-52 0 l-30 -8 12 10 -16 12 34 -4z', '#ffcf5c'); d.pose(); d.fin()
    q = d.r; d.bouge('pulse', .07, 1.1, pivot=(1690, 640)); d.lueur(1640, 660, 190, '#ffb03b', 1)
    for e, c in [(1, '#ff7a2f'), (.68, '#ffc33d'), (.36, '#fff6d6')]: d.tracé('M' + ' L'.join(f'{1690+math.cos(a*math.pi/9)*e*(118 if a%2 else 66):.0f} {640+math.sin(a*math.pi/9)*e*(118 if a%2 else 66):.0f}' for a in range(18)) + 'z', c)
    d.pose()
    for _ in range(16): d.rect(1690+q.randint(-190, 190), 600+q.randint(-150, 80), 13, 13, q.choice(['#a3562f', '#86d04a', '#ffc33d']), 3)
    d.groupe(2220, 250, 1.1, 7); d.bouge('balance', 5, 5, pivot=(0, -80)); d.tracé('M-74 0 q0 -78 74 -78 t74 78 q-18 -16 -37 0 q-18 -16 -37 0 q-18 -16 -37 0 q-19 -16 -37 0z', '#ffe9c9'); d.tracé('M-37 0 q0 -70 37 -78 q37 8 37 78 q-18 -16 -37 0 q-18 -16 -37 0z', '#ff6c5c'); d.tracé('M-72 2 L-22 84 M72 2 L22 84 M0 0 V84', t='#fff', e=3); d.rect(-32, 82, 64, 56, '#b97a3e', 6); d.tracé('M-32 100 h64 M0 82 v56', t='#7c4a1f', e=5); d.pose(); d.fin()
    d.rect(0, 800, 2560, 80, '#2a2a72', a=.85); d.tracé('M0 802 ' + ' '.join(f'q20 -16 40 0 t40 0' for _ in range(32)), t='#8f9cff', e=6, a=.8)
    return d

def expedition():
    d = Dessin(6); d.rect(0, 0, 2560, 880, d.degrade('#04100f', '#0b2a2a', '#1f5650')); d.etoiles(130, 420); d.lueur(1560, 180, 420, '#a9ffd9', .5); d.rond(1560, 180, 96, '#d8f5df'); [d.rond(a, b, r, '#a8cfb8', .6) for a, b, r in [(1530, 150, 20), (1590, 205, 28), (1545, 222, 12)]]
    d.effet('etoiles', 40, 380, 1100); d.crete(520, 90, '#123f3c', 2, a=.8); d.crete(610, 70, '#0c2f2d', 11)
    # silhouette dans la brume
    d.groupe(1330, 590, 1.35); d.tracé('M-40 60 L-26 -120 Q-20 -210 0 -214 Q22 -210 28 -120 L44 60 M-24 -110 Q-90 -60 -84 40 M26 -110 Q88 -50 92 44 M-84 40 l-12 26 M-84 40 l4 28 M92 44 l-6 26 M92 44 l14 24', '#051514', '#051514', 20); d.bouge('scintille', .1, 5); d.rond(-9, -184, 6, '#fff7c4'); d.rond(12, -184, 6, '#fff7c4'); d.pose(); d.fin()
    d.crete(680, 34, '#0a2322', 21)
    # vaisseau ouvert
    c = d.degrade('#8f7f63', '#4c4030'); d.tracé('M2040 640 l-34 100 M2480 640 l40 100', t='#2c251b', e=24); d.tracé('M2010 330 q10 -60 80 -64 h330 q90 4 110 80 v300 h-520z', c, '#241d14', 8)
    d.lueur(2210, 520, 420, '#ffd27a', .75); d.rect(2070, 356, 280, 290, '#ffdf9a', 14); d.rect(2070, 356, 280, 290, d.degrade('#fff0c4', '#e8a94e'), 14); d.tracé('M2070 646 h280 l60 90 h-420z', '#6d5c42', '#241d14', 6)
    for i in range(5): d.tracé(f'M{2050-i*13+0} {662+i*16} h{320+i*26}', t='#3a3022', e=4)
    d.rect(2386, 380, 104, 74, '#143a36', 12); d.rect(2396, 390, 84, 54, '#6dffc9', 8, .75); d.tracé('M2402 420 h18 l8 -18 12 30 8 -12 h24', t='#063', e=5); d.tracé('M2240 266 v-70', t='#241d14', e=8); d.bouge('scintille', .15, 1.8); d.rond(2240, 190, 13, '#ff4f4f'); d.lueur(2240, 190, 80, '#ff4f4f', .8); d.pose()
    d.groupe(2150, 645, .95); d.rect(-30, -60, 60, 60, '#9b6a3a', 5); d.tracé('M-30 -40 h60 M0 -60 v60', t='#5c3a1b', e=5); d.rect(50, -44, 54, 44, '#7c8a92', 5); d.fin()
    def equipier(x, y, mx, objet, e=1.1, leve=0):
        d.groupe(x, y, e, 0, mx); d.bouge('balance', 1.6, 3.4, pivot=(0, 0)); d.rect(-62, -160, 44, 84, '#5b4a3a', 14); d.rect(-52, -188, 8, 34, '#5b4a3a', 3); d.rond(-48, -190, 7, '#ff5b4d')
        d.tracé('M-14 -60 L-20 -6 M16 -60 L26 -6', t='#c9541b', e=30); d.tracé('M-28 0 h22 M18 0 h22', t='#2a1c14', e=20); d.rect(-36, -156, 76, 108, '#ee6c25', 30); d.rect(-36, -98, 76, 14, '#ffd257', 0); d.rond(6, -186, 42, '#f2ede2'); d.tracé('M-14 -196 q30 -34 58 2 q4 30 -20 36 q-34 0 -38 -38z', '#12343a'); d.tracé('M0 -198 q18 -14 30 -6', t='#9ff5e4', e=6, a=.9)
        d.tracé('M4 -134 L58 -112' if not leve else 'M4 -134 L46 -176', t='#ee6c25', e=26); d.rond(*( (62, -110) if not leve else (50, -180)), 15, '#2a1c14')
        if objet == 'lampe': d.rect(60, -122, 40, 20, '#d9d9d9', 5); d('<linearGradient id="faisceau" x1="0" x2="1"><stop offset="0" stop-color="#fff6c2" stop-opacity=".75"/><stop offset="1" stop-color="#fff6c2" stop-opacity="0"/></linearGradient>'); d.tracé('M100 -114 L470 -210 L470 10z', 'url(#faisceau)')
        if objet == 'canard': d.groupe(98, -128, 1.15); d.rond(0, 6, 34, '#ffcf3d', ry=25); d.rond(20, -28, 21, '#ffcf3d'); d.tracé('M38 -30 l20 6 -20 8z', '#ff7a2f'); d.rond(26, -33, 4, '#201018'); d.tracé('M-14 4 q14 14 28 0', t='#d99a12', e=5); d.fin()
        if objet == 'cloche': d.groupe(98, -120, 1.1); d.tracé('M-34 24 q8 -8 8 -40 q4 -30 26 -30 t26 30 q0 32 8 40z', '#e5b13a', '#8f6512', 5); d.rond(0, 30, 9, '#8f6512'); d.fin()
        d.pose(); d.fin()
    equipier(1812, 722, 1, None, .9, 1); equipier(1990, 736, 1, 'canard'); equipier(1660, 730, -1, 'lampe'); equipier(2466, 736, -1, 'cloche', 1.02)
    d.crete(770, 24, '#071a19', 31); [d('<ellipse cx="%d" cy="%d" rx="%d" ry="34" fill="#8fe6cd" opacity=".16" filter="url(#brume)"/>' % (x, y, l)) for x, y, l in [(1300, 660, 420), (1800, 740, 520), (2350, 760, 360), (700, 700, 520)]]
    return d

def plateau():
    d = Dessin(9); d.rect(0, 0, 2560, 880, d.degrade('#160a3c', '#4a1f8f', '#a945c7', '#ff9bb8')); d.etoiles(110, 480); d.lueur(1950, 420, 760, '#ff8de0', .5)
    for x, y, e in [(1280, 480, 1.3), (2440, 420, 1.2), (900, 640, 1.5), (1500, 160, .7), (1650, 760, 1.6)]: d.bouge('flotte', 4, 12, 0, 30); d.nuage(x, y, e, '#ffd3f3', .4); d.pose()
    def ile(x, y, l):
        d.tracé(f'M{x-l} {y} q{l*.3} {l*.75} {l} {l*.9} q{l*.7} {-l*.15} {l} {-l*.9}z', d.degrade('#7c3fa8', '#35155f')); d.rond(x, y, l, '#3aa86a', ry=l*.23); d.rond(x, y-8, l, '#7ae08a', ry=l*.22)
    ile(1430, 640, 190); ile(1880, 560, 250); ile(2310, 430, 190)
    pts = [(1310+i*0, 0) for i in range(0)]; ch = [(1330, 640), (1412, 610), (1498, 634), (1580, 596), (1660, 560), (1746, 574), (1826, 540), (1912, 566), (1996, 544), (2066, 496), (2136, 452), (2214, 416), (2300, 424)]
    d.tracé('M' + ' L'.join(f'{x} {y}' for x, y in ch), t='#fff', e=12, a=.45); cs = ['#ff5c7c', '#4fc3ff', '#ffd23f', '#7cf29a', '#b58bff']
    for i, (x, y) in enumerate(ch):
        c = cs[i % 5]; d.rond(x, y+9, 38, '#2a1050', .6, ry=17); d.rond(x, y, 38, c, ry=17); d.rond(x, y-2, 27, '#fff', .35, ry=11)
        if i in (2, 7): d(f'<text x="{x}" y="{y+9}" font-family="Bri" font-weight="800" font-size="30" text-anchor="middle" fill="#2a1050">?</text>')
    for k, a in enumerate([(1412, 606, '#ff8a3d', 1.2, -4), (1826, 534, '#4fd8d0', 1.25, 5), (2066, 492, '#ff6fb5', 1.15, -6, -1), (1660, 440, '#ffe14d', 1.15, 14)]): d.bouge('saute', [10, 14, 10, 46][k], [2.2, 2.8, 2.5, 1.7][k]); boule(d, *a); d.pose()
    d.tracé('M1640 470 v44 M1662 474 v52 M1684 468 v36', t='#fff', e=6, a=.6)
    d.lueur(2330, 300, 260, '#ffe27a', .95); d.groupe(2330, 416, 1.45); d.rect(-42, -26, 84, 26, '#7a4a12', 6); d.rect(-12, -52, 24, 30, '#e0a52a'); d.tracé('M-46 -136 h92 q4 88 -46 92 q-50 -4 -46 -92z', d.degrade('#fff0a8', '#f2b02e')); d.tracé('M-46 -122 q-34 -4 -30 24 q6 26 40 28 M46 -122 q34 -4 30 24 q-6 26 -40 28', t='#f2b02e', e=11); d.tracé('M0 -122 l7 16 17 2 -13 11 4 17 -15 -9 -15 9 4 -17 -13 -11 17 -2z', '#fff'); d.fin()
    def de(x, y, e, r):
        d.groupe(x, y, e, r); d.bouge('flotte', 14, 4.5, 9); d.tracé('M0 -92 L80 -48 L0 -4 L-80 -48z', '#fff'); d.tracé('M-80 -48 L0 -4 V92 L-80 46z', '#d9c8f5'); d.tracé('M80 -48 L0 -4 V92 L80 46z', '#b49be3')
        d.rond(0, -48, 13, '#ff3d6e', ry=8)
        for a, b in [(-56, -10), (-24, 56), (-40, 22)]: d.rond(a, b, 7, '#3a1470', ry=10)
        for a, b in [(22, 14), (58, -8), (22, 58), (58, 34)]: d.rond(a, b, 7, '#3a1470', ry=10)
        d.pose(); d.fin()
    de(1470, 265, 1.25, -14); de(2090, 250, .8, 18)
    d.groupe(2470, 640, 1.2, 8); d.rond(0, 0, 52, '#1c1230'); d.rond(-18, -20, 13, '#fff', .35); d.rect(-14, -66, 28, 20, '#4a3a68', 4); d.tracé('M0 -66 q6 -34 36 -30', t='#e9c48b', e=7); d.fin(); d.bouge('pulse', .25, .7); d.lueur(2520, 526, 70, '#ffb03b', 1); d.rond(2520, 526, 10, '#fff6d6'); d.pose(); d.effet('chute', 1200, 2540, 0, 420, 'confetti', 26, 8, 14)
    for _ in range(70): x, y = d.r.randint(1250, 2540), d.r.randint(60, 760); d(f'<rect x="{x}" y="{y}" width="{d.r.choice([9,13])}" height="{d.r.choice([9,20])}" rx="3" fill="{d.r.choice(cs+["#fff"])}" opacity=".75" transform="rotate({d.r.randint(0,90)} {x} {y})"/>') if y < 330 else None
    return d

def golf():
    d = Dessin(12); d.rect(0, 0, 2560, 880, d.degrade('#123a6b', '#3d8cc4', '#ffd9a0')); d.lueur(1420, 420, 520, '#fff2c0', .8); d.rond(1420, 420, 66, '#fff8dc')
    for x, y, e in [(1240, 190, 1.4), (1900, 120, 1), (2380, 200, 1.5), (700, 260, 1.5), (1680, 300, .7)]: d.bouge('flotte', 3, 12, 0, 36); d.nuage(x, y, e, '#fff', .7); d.pose()
    d.crete(560, 70, '#2f7f78', 4, a=.7); d.crete(620, 60, '#2c8a56', 15)
    # moulin
    d.groupe(2450, 640, 1.25); d.tracé('M-52 0 L-34 -190 h68 L52 0z', '#fff4e2'); d.tracé('M10 -190 h24 L52 0 h-24z', '#dcc3a8'); d.tracé('M-44 -186 L0 -236 L44 -186z', '#e0344b'); d.tracé('M-18 0 v-34 a18 18 0 0 1 36 0 v34z', '#3a1c2a')
    d.bouge('tourne', 16, pivot=(0, -186))
    for a in (20, 110, 200, 290): d(f'<g transform="translate(0 -186) rotate({a})"><rect x="-4" y="-128" width="8" height="128" fill="#7a4a2a"/><rect x="4" y="-124" width="30" height="86" rx="4" fill="#fff" opacity=".92"/><path d="M4 -96 h30 M4 -68 h30" stroke="#7a4a2a" stroke-width="4"/></g>')
    d.rond(0, -186, 11, '#7a4a2a'); d.pose(); d.fin()
    d.tracé('M1080 880 Q1240 640 1640 660 T2560 600 V880z', d.degrade('#63c04a', '#1f6b3a')); d.tracé('M1560 700 Q1720 640 1960 668 T2250 730 Q2150 800 1880 792 T1560 700z', '#9be564'); d.tracé('M2280 720 q90 -50 200 -16 q50 40 -30 66 q-160 30 -170 -50z', '#f5dda2'); d.tracé('M2300 724 q80 -36 160 -10', t='#d3b06a', e=7)
    d.rond(1850, 726, 24, '#143c22', ry=9); d.tracé('M1850 726 V470', t='#fff', e=9); d.tracé('M1850 474 l116 36 -116 42z', '#ff3d6e'); d(f'<text x="1878" y="526" font-family="Bri" font-weight="800" font-size="34" fill="#fff">L</text>')
    d.tracé('M1330 640 Q1520 150 1800 420 Q1826 470 1836 560', t='#fff', e=7, a=.85, plus='stroke-dasharray="2 24"'); d.rond(1838, 590, 19, '#fff'); [d.rond(1838+a, 590+b, 2.6, '#b9c4cf') for a, b in [(-7, -5), (4, -8), (0, 3), (8, 2), (-6, 7)]]
    # voiturette en plein saut
    d.tracé('M1990 640 q30 -70 90 -110', t='#fff', e=8, a=.5); d.tracé('M1960 600 q30 -70 90 -110', t='#fff', e=6, a=.35)
    d.groupe(2160, 470, 1.35, -16); d.bouge('flotte', 14, 3.2, 4); d.tracé('M-92 -128 q90 -26 188 0 l-6 18 h-176z', '#fff'); d.tracé('M-78 -112 L-86 0 M82 -112 L104 -14', t='#dfe7ee', e=8); boule(d, -24, -14, '#ff8a3d', .92, -8); boule(d, 42, -18, '#b58bff', .92, 10); d.tracé('M-112 -8 q4 -34 40 -34 h30 v26 h70 l16 -30 h46 q34 6 36 44 v22 h-238z', d.degrade('#ff5c7c', '#c4214b')); d.rect(-112, 8, 238, 12, '#7d1231', 5); d.rond(128, -8, 10, '#fff3b0')
    for a in (-66, 82): d.rond(a, 28, 31, '#1f2430'); d.rond(a, 28, 14, '#cfd6e0')
    d.tracé('M-120 -20 l-24 -86', t='#cfd6e0', e=7); d.tracé('M-150 -112 q-18 0 -16 16 l20 4z', '#8b97a8'); d.pose(); d.fin()
    # joueur en plein swing
    d.bouge('balance', 2.5, 3, pivot=(1330, 712)); boule(d, 1330, 712, '#4fd8d0', 1.55, 6); d.tracé('M1382 640 L1452 560 L1500 480', t='#e6ebf0', e=9); d.tracé('M1500 480 q34 -4 32 24 l-26 4z', '#8b97a8'); d.rond(1384, 640, 15, '#4fd8d0'); d.pose(); d.tracé('M1270 690 q-60 -190 120 -250', t='#fff', e=10, a=.35)
    boule(d, 2110, 772, '#ffe14d', 1.15, 82); d.tracé('M1990 730 l-20 -20 M1984 756 h-28 M2000 700 l-6 -26', t='#fff', e=7, a=.9)
    for _ in range(90): x = d.r.randint(1150, 2540); y = d.r.randint(790, 870); d.tracé(f'M{x} {y} l-5 -16 M{x} {y} l5 -18', t='#8fe06a', e=4, a=.6)
    return d

def sommet():
    d = Dessin(15); d.rect(0, 0, 2560, 880, d.degrade('#1a1446', '#6a2f7f', '#f06d6a', '#ffcf8a')); d.etoiles(90, 330); d.lueur(1500, 520, 640, '#ffe0a0', .85); d.rond(1500, 520, 74, '#fff2cc')
    d.tracé('M900 880 L1180 470 L1290 560 L1450 390 L1640 610 L1800 500 L2000 880z', '#b04f78'); d.tracé('M0 880 L300 560 L520 680 L760 500 L1100 760 L1300 660 L1560 880z', '#6d3266')
    d.groupe(-20, 96)
    roche = d.degrade('#7d5a9c', '#2f1d4d'); d.tracé('M1420 880 L1560 700 L1640 716 L1760 520 L1830 536 L1960 330 L2020 344 L2150 130 L2230 210 L2300 200 L2420 400 L2560 520 V880z', roche); d.tracé('M2150 130 L2230 210 L2300 200 L2420 400 L2560 520 V880 H2240 L2300 620 L2200 500 L2250 350z', '#1f1238', a=.45)
    d.tracé('M2150 130 L2070 262 L2110 250 L2130 300 L2170 240 L2200 292 L2236 248 L2280 262 L2300 200 L2230 210z', '#fff7ff'); d.tracé('M1760 520 l-40 66 34 -6 20 34 24 -44 32 -34z M1960 330 l-50 80 40 -8 20 40 22 -54 28 -44z', '#f3e6ff', a=.92)
    for a in ['M1660 760 l60 -60 40 20', 'M1900 620 l50 -90 50 30', 'M2090 460 l30 -80 50 40', 'M1980 780 l80 -70 60 40']: d.tracé(a, t='#b18fd0', e=6, a=.5)
    d.tracé('M2168 140 V44', t='#fff', e=8); d.tracé('M2168 46 l-96 28 96 32z', '#ff3d6e')
    d.tracé('M1590 646 Q1690 640 1776 462 Q1870 470 1974 276 Q2050 270 2120 100', t='#ffe14d', e=7)
    def grimpeur(x, y, c, b, r=0, e=1.1, bras=0, seul=True):
        d.groupe(x, y, e, r); seul and d.bouge('balance', 2.2, 3, pivot=(0, 0)); d.tracé('M-6 -44 L-24 -20 L-14 4 M12 -44 L30 -26 L26 0', t='#2a1c3f', e=19); d.tracé('M-22 6 h16 M22 4 h16', t='#ffcf5c', e=13); d.rect(-54, -112, 40, 66, b, 13); d.rect(-52, -126, 36, 17, '#ffe9c9', 8); d.rect(-26, -112, 52, 74, c, 23)
        d.tracé('M12 -96 L48 -124 M8 -84 L44 -72' if not bras else 'M12 -98 L34 -150 M-12 -98 L-30 -152', t=c, e=17); d.rond(4, -138, 27, '#f2c3a4'); d.tracé('M-24 -142 q4 -34 30 -34 t28 32z', b); d.rond(6, -178, 9, '#fff'); d.rond(12, -138, 3.6, '#25102a'); d.rond(24, -138, 3.6, '#25102a'); d.tracé('M12 -126 q8 7 14 0', t='#25102a', e=4); seul and d.pose(); d.fin()
    grimpeur(1600, 706, '#4fd8d0', '#ff5c7c'); grimpeur(1790, 526, '#ffb52e', '#4a6bff', -6); grimpeur(1986, 336, '#ff6fb5', '#2fae7f', -6); grimpeur(2212, 196, '#7cf29a', '#ff7a2f', 0, 1.05, 1)
    # celui qui pend au bout de la corde
    d.bouge('balance', 4, 4.4, pivot=(1986, 330)); d.tracé('M1986 330 Q1890 420 1880 600', t='#ffe14d', e=6); grimpeur(1884, 764, '#b58bff', '#ffd23f', 10, 1, 1, False); d.pose()
    # bivouac
    d.lueur(2400, 640, 300, '#ff9d3d', .9); d.tracé('M2250 716 H2560 V880 H2220z', '#241640'); d.tracé('M2420 716 L2500 590 L2580 716z', '#ff7a45'); d.tracé('M2480 716 L2500 620 L2524 716z', '#3a1c2a'); d.tracé('M2320 716 l60 -14 M2380 716 l-60 -14', t='#7a4a2a', e=12); d.bouge('pulse', .12, .8, pivot=(2350, 704)); d.tracé('M2350 704 q-34 -30 -6 -70 q4 22 16 20 q-4 -34 16 -48 q0 34 18 52 q16 30 -12 46z', '#ffb03b'); d.tracé('M2354 704 q-14 -18 2 -38 q10 14 14 10 q12 18 -2 28z', '#fff3b0'); d.pose()
    d.fin(); d.rect(1380, 860, 1180, 20, '#241640')
    for x, y, e in [(1250, 700, 1.5), (2440, 330, .8), (760, 780, 1.6)]: d.nuage(x, y, e, '#ffd9c9', .5)
    d.effet('chute', 1000, 2560, 0, 880, '#ffffff', 60, 14, 4)
    return d

def manoir():
    d = Dessin(18); d.rect(0, 0, 2560, 880, d.degrade('#0d0a22', '#251a4a', '#1a1233')); 
    for x in range(1080, 2560, 74): d.rect(x, 0, 37, 640, '#fff', a=.025)
    def fenetre(x, lune):
        d.lueur(x, 300, 330, '#8fb4ff', .55); d.tracé(f'M{x-92} 520 V260 a92 92 0 0 1 184 0 V520z', '#0a0820'); d.tracé(f'M{x-78} 508 V260 a78 78 0 0 1 156 0 V508z', d.degrade('#5a7fe0', '#a9c8ff')); lune and d.rond(x+22, 262, 34, '#fffbe0'); d.tracé(f'M{x} 182 V508 M{x-78} 330 H{x+78} M{x-78} 420 H{x+78}', t='#0a0820', e=9); d.tracé(f'M{x-78} 508 L{x-330} 820 H{x-90} L{x+78} 508z', '#a9c8ff', a=.1)
    fenetre(1560, True); fenetre(2210, False)
    for x, y, c in [(1330, 300, '#7c3f56'), (1884, 200, '#3f6b5c'), (2450, 280, '#6b5a2f')]:
        d.rect(x-62, y-78, 124, 156, '#c8963c', 8); d.rect(x-48, y-64, 96, 128, c, 4); d.rond(x, y-6, 26, '#1a1030'); d.tracé(f'M{x-42} {y+64} q42 -70 84 0z', '#1a1030'); d.rond(x-9, y-10, 4.5, '#ffe14d'); d.rond(x+9, y-10, 4.5, '#ffe14d')
    d.tracé('M0 640 H2560 V880 H0z', '#1b1236'); d.rect(0, 618, 2560, 22, '#3a2866')
    for i in range(-6, 16):
        for j in range(3):
            if (i+j) % 2: continue
            f = lambda u, k: 1900+(u-5)*(150+k*70); a, b, y1, y2 = f(i, j), f(i+1, j), 640+[0, 58, 138][j], 640+[58, 138, 240][j]; g = lambda u, k: 1900+(u-5)*(150+(k+1)*70)
            d.tracé(f'M{a} {y1} H{b} L{g(i+1, j)} {y2} H{g(i, j)}z', '#4a3480', a=.55)
    # porte et monstre
    d.tracé('M1690 636 V380 a78 78 0 0 1 156 0 V636z', '#020108'); d.tracé('M1690 636 V380 a78 78 0 0 1 156 0 V636', t='#6b4a2a', e=14); d.bouge('scintille', .15, 4); d.rond(1746, 420, 15, '#ff4d5e'); d.rond(1792, 414, 19, '#ff4d5e'); d.rond(1746, 420, 5, '#fff'); d.rond(1792, 414, 6, '#fff'); d.lueur(1768, 418, 120, '#ff4d5e', .6); d.pose(); d.tracé('M1732 470 l12 16 12 -16 12 16 12 -16 12 16 12 -16', t='#f5e6d3', e=6); d.tracé('M1846 560 q26 -8 34 12 M1846 580 q24 2 28 20', t='#0a0614', e=13)
    # lustre
    d.bouge('balance', 1.6, 5, pivot=(2040, 0)); d.tracé('M2040 0 V70', t='#c8963c', e=8); d.tracé('M1930 90 q110 90 220 0 M2040 70 V130', t='#c8963c', e=11)
    for x, y in [(1930, 84), (2040, 62), (2150, 84), (1986, 112), (2094, 112)]: d.rect(x-6, y-34, 12, 34, '#fff3d6', 3); d.lueur(x, y-46, 76, '#ffc45c', .9); d.tracé(f'M{x} {y-64} q14 18 0 30 q-14 -12 0 -30z', '#ffe9a8')
    d.pose()
    def robot(x, y, c, f, mx=1, e=1.2, ouvert=0):
        d.groupe(x, y, e, 0, mx); d.bouge('flotte', 5, 2.6, 2.5); d.rond(0, 4, 50, '#000', .35, ry=10); d.tracé('M-18 -26 v24 M18 -26 v24', t='#1c1530', e=15); d.tracé('M-14 2 h-8 M22 2 h12', t='#1c1530', e=13); d.tracé('M-42 -88 h84 v34 q-4 32 -42 32 t-42 -32z', c); d.rect(-42, -88, 84, 11, f)
        d.groupe(0, -92, 1, -ouvert); d.tracé('M-42 -6 q0 -60 42 -60 t42 60z', c); d.tracé('M-26 -34 q8 -18 24 -20', t='#fff', e=7, a=.5); d.fin()
        d.rond(12, -92, 15, '#fff'); d.rond(-18, -92, 15, '#fff'); d.rond(17, -92, 6, '#140a24'); d.rond(-12, -92, 6, '#140a24'); d.pose(); d.fin()
    d.tracé('M1590 640 Q1760 470 1990 470', t='#4fd8d0', e=12, a=.35); d.tracé('M1590 640 Q1760 470 1990 470', t='#c9fff6', e=4); d.tracé('M2330 650 Q2250 520 2110 480', t='#ffb52e', e=12, a=.35); d.tracé('M2330 650 Q2250 520 2110 480', t='#fff0c9', e=4)
    d.bouge('flotte', 11, 4.2, 3); d.lueur(2050, 470, 230, '#a9f5ff', .5); d.groupe(2050, 560, 1.35, 9); d.tracé('M-24 -150 h48 q-4 26 10 40 q42 34 22 84 q-12 26 -30 26 h-52 q-18 0 -30 -26 q-20 -50 22 -84 q14 -14 10 -40z', d.degrade('#ffffff', '#a9c4ee')); d.tracé('M-48 -72 q48 24 96 0 M-56 -48 q56 28 112 0', t='#3b62c9', e=8); d.rond(0, -28, 13, '#3b62c9'); d.tracé('M-24 -150 h48', t='#e5b13a', e=10); d.fin(); d(f'<text x="2150" y="380" font-family="Bri" font-weight="800" font-size="46" fill="#7cf29a" stroke="#0d2a1a" stroke-width="10" paint-order="stroke">$ 24 000</text>'); d.pose()
    robot(1540, 740, '#4fd8d0', '#1f8f88', 1, 1.3, 14); robot(2380, 748, '#ffb52e', '#b5700f', -1, 1.3, 20); robot(1800, 782, '#ff6fb5', '#b03377', -1, 1.15, 34); robot(2170, 796, '#8d6bff', '#5130b5', 1, 1.15, 6)
    d.tracé('M1890 690 l24 -22 M1900 716 l32 -4 M1874 668 l8 -30', t='#fff', e=7, a=.9)
    return d

def appel():
    d = Dessin(21); d.rect(0, 0, 2560, 880, d.degrade('#0f0a26', '#2b1560', '#120a2c', x2=1)); d.lueur(1900, 400, 900, '#8d4bff', .6); d.lueur(2420, 700, 420, '#ff5cb0', .45); d.lueur(1300, 160, 360, '#3dd8ff', .3)
    for i in range(26): x, y = d.r.randint(1000, 2550), d.r.randint(20, 860); d(f'<rect x="{x}" y="{y}" width="26" height="26" rx="6" fill="none" stroke="#b58bff" stroke-width="4" opacity=".18" transform="rotate({d.r.randint(0,90)} {x} {y})"/>')
    def tuile(x, y, fond, fond2, peau, chev, genre, pull, casque, expr, spect):
        i = f'c{x}{y}'; L, H = 372, 250; d.bouge('flotte', 6, 5, .8)
        d.rect(x-7, y-7, L+14, H+14, casque, 34, .9); d(f'<clipPath id="{i}"><rect x="{x}" y="{y}" width="{L}" height="{H}" rx="28"/></clipPath><g clip-path="url(#{i})">'); d.rect(x, y, L, H, d.degrade(fond, fond2)); d.lueur(x+60, y+50, 150, '#fff', .22); d.rect(x+268, y+40, 84, 10, '#fff', 3, .25)
        for k, h in enumerate([34, 46, 30, 40]): d.rect(x+276+k*17, y+40-h, 13, h, ['#ff5c7c', '#ffd23f', '#4fd8d0', '#fff'][k], 2, .45)
        d.groupe(x+L/2, y+148, 1.12)
        if genre == 'long': d.tracé('M-70 -10 q0 -78 70 -78 t70 78 q10 80 0 130 h-140 q-10 -50 0 -130z', chev)
        if genre == 'boucles': [d.rond(62*math.cos(a/7*math.pi), -22-52*math.sin(a/7*math.pi), 31, chev) for a in range(8)]
        d.tracé('M-110 140 q0 -72 70 -80 h80 q70 8 70 80z', pull); d.rect(-20, 34, 40, 40, peau, 16); d.rect(-20, 44, 40, 14, '#000', 6, .12); d.rond(0, -6, 52, peau, ry=58)
        if genre == 'court': d.tracé('M-54 -10 q-6 -64 54 -66 t54 66 q-12 -34 -40 -36 q-40 4 -68 36z', chev)
        if genre == 'long': d.tracé('M-52 -4 q0 -58 52 -60 t52 60 q-20 -36 -56 -40 q-20 26 -48 40z', chev)
        if genre == 'boucles': [d.rond(a, -52+abs(a)*.18, 20, chev) for a in (-38, -14, 12, 36)]
        if genre == 'bonnet': d.tracé('M-56 -26 q2 -58 56 -58 t56 58z', chev); d.rect(-60, -40, 120, 20, '#fff', 10, .85); d.rond(0, -88, 13, '#fff')
        if genre == 'barbe': d.tracé('M-54 -14 q-4 -62 54 -62 t54 62 q-14 -30 -54 -32 t-54 32z', chev); d.tracé('M-52 -4 q2 62 52 62 t52 -62 q-8 24 -28 22 q-24 -8 -48 0 q-20 2 -28 -22z', chev)
        if genre == 'chignon': d.rond(0, -84, 24, chev); d.tracé('M-54 -6 q-2 -66 54 -66 t54 66 q-10 -40 -54 -42 t-54 42z', chev)
        o = '#25102a'
        if expr == 'rire': d.tracé('M-30 -10 q9 -12 18 0 M12 -10 q9 -12 18 0', t=o, e=6); d.tracé('M-22 14 h44 q-2 30 -22 30 t-22 -30z', '#5c1430'); d.tracé('M-14 14 h28 v8 h-28z', '#fff')
        if expr == 'surprise': [d.rond(a, -10, 11, '#fff') or d.rond(a, -10, 5, o) for a in (-21, 21)]; d.rond(0, 26, 11, '#5c1430', ry=15); d.tracé('M-32 -32 q10 -8 20 -2 M12 -34 q10 -6 20 2', t=o, e=5)
        if expr == 'malin': d.rond(-20, -8, 6, o); d.tracé('M12 -8 h18', t=o, e=6); d.tracé('M-14 20 q18 14 30 -4', t=o, e=5); d.tracé('M-32 -24 l22 6 M12 -28 q10 -6 20 0', t=o, e=5)
        if expr == 'pleure': d.tracé('M-30 -6 q9 8 18 0 M12 -6 q9 8 18 0', t=o, e=6); d.tracé('M-16 30 q16 -18 32 0', t=o, e=5); d.tracé('M-24 4 q-10 16 0 22 q10 -6 0 -22z M24 4 q-10 16 0 22 q10 -6 0 -22z', '#6fd0ff')
        if expr == 'cool': d.rect(-40, -20, 34, 22, '#140a24', 8); d.rect(6, -20, 34, 22, '#140a24', 8); d.tracé('M-8 -12 h16', t='#140a24', e=5); d.tracé('M-16 20 q16 14 32 0', t=o, e=5)
        d.tracé('M-60 -8 q-4 -76 60 -76 t60 76', t='#160c26', e=13); d.rect(-74, -24, 25, 48, '#160c26', 12); d.rect(49, -24, 25, 48, '#160c26', 12); d.rect(-77, -14, 8, 28, casque, 4); d.rect(69, -14, 8, 28, casque, 4); d.tracé('M-62 22 q4 28 34 24', t='#160c26', e=6); d.rond(-26, 46, 8, '#160c26'); d.fin(); d('</g>')
        d.rect(x+16, y+H-46, 112, 32, '#0c0718', 16, .75); d.rond(x+34, y+H-30, 6.5, '#ff3d4f'); d(f'<text x="{x+50}" y="{y+H-22}" font-family="Bri" font-weight="700" font-size="23" fill="#fff">{spect}</text>'); d.pose()
    d.groupe(1960, 400, 1, -4); d.groupe(-1960, -374)
    T = [('#ff8a5c', '#c4376b', '#f0bd97', '#2b1230', 'court', '#2fae9f', '#4fd8d0', 'rire', '12,4 k'), ('#4f7bff', '#2a2f9c', '#8a5638', '#1c0d18', 'boucles', '#ffb52e', '#ffd23f', 'surprise', '8,1 k'), ('#2fae9f', '#14545c', '#f2c3a4', '#c2417c', 'long', '#6e4bff', '#ff6fb5', 'malin', '9,7 k'),
        ('#8d4bff', '#43208f', '#e9b48e', '#6b341c', 'barbe', '#d63a4a', '#ff7a45', 'cool', '15 k'), ('#ff6fb5', '#9c2f7f', '#f5cdb0', '#3f74d6', 'bonnet', '#2c3560', '#8fe0ff', 'pleure', '6,3 k'), ('#ffc23d', '#d9682b', '#6b3f2a', '#140a12', 'chignon', '#3aa86a', '#7cf29a', 'rire', '11 k')]
    for k, t in enumerate(T): tuile(1330+(k % 3)*410, 96+(k // 3)*290, *t)
    d.fin(); d.fin()
    def coeur(x, y, e, c, a=.95): d(f'<path transform="translate({x} {y}) scale({e})" d="M0 24 C-44 -6 -26 -40 0 -18 C26 -40 44 -6 0 24z" fill="{c}" opacity="{a}"/>')
    for a in [(1290, 420, .9, '#ff6fb5'), (1256, 340, .6, '#ffd23f'), (1296, 270, .45, '#b58bff'), (2520, 500, .8, '#4fd8d0'), (2500, 420, .5, '#ff6fb5'), (1270, 560, .5, '#4fd8d0')]: d.bouge('flotte', 12, 3.4, 8); coeur(*a); d.pose()
    d.effet('montee', 1220, 2540, 100, 860, '#ff8fd0', 14, 9, 6); d.groupe(1240, 660, 1, -6); d.bouge('flotte', 8, 3.8, 3); d.rect(0, 0, 122, 68, '#fff', 30); d.tracé('M84 60 l34 36 -8 -44z', '#fff'); d('<text x="61" y="48" font-family="Bri" font-weight="800" font-size="40" text-anchor="middle" fill="#6a2ee0">GG</text>'); d.pose(); d.fin()
    return d

if __name__ == '__main__':
    for n, f in dict(vers=vers, expedition=expedition, plateau=plateau, golf=golf, sommet=sommet, manoir=manoir, appel=appel).items(): f().sauver(os.path.join(sys.argv[1], 'lundiz_' + n + '_n'))
