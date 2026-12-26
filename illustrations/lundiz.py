"""Dessine l'illustration de la soirée Lundiz (2560 x 880). Usage : python lundiz.py sortie.svg"""
import math, random, sys
random.seed(7)
from scenes import Dessin
D=Dessin(7); w=lambda x: D(x)
D.defs.append('''<linearGradient id="mur" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#150b2e"/><stop offset=".55" stop-color="#2a1253"/><stop offset="1" stop-color="#180b33"/></linearGradient>
<radialGradient id="lueur" cx="1950" cy="400" r="1050" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#b06bff" stop-opacity=".75"/><stop offset=".45" stop-color="#7a35e0" stop-opacity=".34"/><stop offset="1" stop-color="#3b1580" stop-opacity="0"/></radialGradient>
<linearGradient id="ciel" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5a3bff"/><stop offset=".5" stop-color="#d25bff"/><stop offset="1" stop-color="#ffb27a"/></linearGradient>
<linearGradient id="nuitv" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d1238"/><stop offset="1" stop-color="#3c2a78"/></linearGradient>
<linearGradient id="canape" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5b2d8f"/><stop offset=".18" stop-color="#3d1c69"/><stop offset="1" stop-color="#1c0c36"/></linearGradient>
<linearGradient id="titre" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fffbe8"/><stop offset="1" stop-color="#ffd257"/></linearGradient>
<filter id="flouS"><feGaussianBlur stdDeviation="26"/></filter><filter id="doux" x="-1.5" y="-1.5" width="4" height="4"><feGaussianBlur stdDeviation="7"/></filter>
<clipPath id="ecran"><rect x="1500" y="176" width="900" height="452" rx="26"/></clipPath>
<clipPath id="vitre"><rect x="560" y="120" width="560" height="470" rx="14"/></clipPath>''')
w('''<rect width="2560" height="880" fill="url(#mur)"/>''')
# fenêtre et ville
w('<g><rect x="542" y="102" width="596" height="506" rx="22" fill="#0b0620"/><g clip-path="url(#vitre)"><rect x="560" y="120" width="560" height="470" fill="url(#nuitv)"/><circle cx="960" cy="215" r="46" fill="#fff1cf"/><circle cx="942" cy="204" r="40" fill="#161a48" opacity=".9"/>')
for _ in range(45): w(f'<circle cx="{random.randint(565,1115)}" cy="{random.randint(125,390)}" r="{random.choice([1.5,2,3])}" fill="#fff" opacity="{random.uniform(.3,.9):.2f}"/>')
x=555
while x<1120:
    l=random.randint(48,92); h=random.randint(110,250); w(f'<rect x="{x}" y="{590-h}" width="{l}" height="{h}" fill="{random.choice(["#1b1445","#231a55","#150f38"])}"/>')
    for i in range(x+10,x+l-12,18):
        for j in range(590-h+14,580,26):
            if random.random()<.45: w(f'<rect x="{i}" y="{j}" width="8" height="12" rx="1.5" fill="{random.choice(["#ffc46b","#ff8fd0","#8fe0ff"])}" opacity="{random.uniform(.5,1):.2f}"/>')
    x+=l+4
w('</g><rect x="834" y="120" width="12" height="470" fill="#0b0620"/><rect x="560" y="350" width="560" height="10" fill="#0b0620"/></g>')
# étagère
w('<g><rect x="1210" y="330" width="220" height="14" rx="5" fill="#120726"/><rect x="1210" y="520" width="220" height="14" rx="5" fill="#120726"/>')
for i,(h,c) in enumerate([(92,"#ff5c9e"),(110,"#ffc857"),(84,"#4fd8d0"),(102,"#8d6bff"),(76,"#ff8552")]): w(f'<rect x="{1224+i*25}" y="{330-h}" width="20" height="{h}" rx="3" fill="{c}" opacity=".8"/>')
w('<path d="M1366 330 q-6 -40 14 -62 q22 22 14 62z M1384 300 q18 -34 40 -30 q-2 28 -36 44z M1376 302 q-14 -32 -34 -30 q0 26 30 44z" fill="#2fb58c"/>')
w('<path d="M1242 520 v-20 h48 v20z M1252 500 v-14 q-28 -4 -26 -44 h80 q2 40 -26 44 v14z" fill="#ffc857"/><path d="M1226 450 q-20 0 -16 18 q4 14 24 14 M1306 450 q20 0 16 18 q-4 14 -24 14" fill="none" stroke="#ffc857" stroke-width="7"/>')
w('<rect x="1346" y="452" width="66" height="66" rx="14" fill="#fff"/>'+''.join(f'<circle cx="{a}" cy="{b}" r="6.5" fill="#6a2ee0"/>' for a,b in [(1363,469),(1395,469),(1379,485),(1363,501),(1395,501)])+'</g>')
w('<rect width="2560" height="880" fill="url(#lueur)"/>')
# écran
w('<rect x="1470" y="146" width="960" height="512" rx="50" fill="#c78bff" opacity=".6" filter="url(#flouS)"/><rect x="1482" y="158" width="936" height="488" rx="40" fill="#0a0518"/><g clip-path="url(#ecran)"><rect x="1500" y="176" width="900" height="452" fill="url(#ciel)"/>')
for i in range(18): 
    a=i*20; w(f'<path d="M1950 520 L{1950+1000*math.cos(math.radians(a)):.0f} {520+1000*math.sin(math.radians(a)):.0f} L{1950+1000*math.cos(math.radians(a+10)):.0f} {520+1000*math.sin(math.radians(a+10)):.0f}z" fill="#fff" opacity=".09"/>')
for cx,cy,s in [(1610,330,1),(2290,300,1.2),(2110,430,.7),(1770,440,.65)]: w(f'<g transform="translate({cx} {cy}) scale({s})" fill="#fff" opacity=".85"><circle cx="-38" cy="8" r="24"/><circle r="36"/><circle cx="42" cy="10" r="26"/><rect x="-60" y="8" width="126" height="26" rx="13"/></g>')
w('<path d="M1500 560 q120 -90 260 -30 t280 -20 t360 10 v120 h-900z" fill="#7b2fd6" opacity=".75"/>')
def plate(x,y,l,c): w(f'<rect x="{x}" y="{y+16}" width="{l}" height="58" rx="16" fill="#6b2a12" opacity=".55"/><rect x="{x}" y="{y}" width="{l}" height="42" rx="17" fill="{c}"/><rect x="{x+12}" y="{y+7}" width="{l-24}" height="9" rx="4.5" fill="#fff" opacity=".5"/>')
plate(1520,560,210,"#39d98a"); plate(1760,512,170,"#ff5c9e"); plate(1960,556,180,"#4fc3ff"); plate(2170,500,210,"#ffc233")
def perso(x,y,c,sang=0,r=0):
    w(f'<g transform="translate({x} {y}) rotate({r})"><ellipse cx="-17" cy="-2" rx="13" ry="9" fill="#2a1040"/><ellipse cx="17" cy="-2" rx="13" ry="9" fill="#2a1040"/><rect x="-36" y="-82" width="72" height="80" rx="34" fill="{c}"/><rect x="-22" y="-66" width="48" height="32" rx="16" fill="#fff"/><circle cx="-5" cy="-50" r="6" fill="#1d0b33"/><circle cx="13" cy="-50" r="6" fill="#1d0b33"/><path d="M-4 -26 q9 9 18 0" stroke="#1d0b33" stroke-width="4" fill="none" stroke-linecap="round"/></g>')
PERSOS=[(1630,560,"#ff8a3d",0,-6),(1846,470,"#4fd8d0",0,10),(2046,556,"#ffe14d",0,-4),(2262,500,"#ff6fb5",0,5)]
w('<path d="M2346 500 v-118" stroke="#fff" stroke-width="8" stroke-linecap="round"/><path d="M2342 384 h-62 l14 20 l-14 20 h62z" fill="#fff"/>')
# confettis : derrière le titre, jamais sur un personnage
VISAGES = [(1630, 560), (1846, 470), (2046, 556), (2262, 500)]
n = 0
while n < 60:
    x, y = random.randint(1515, 2385), random.randint(185, 500)
    if any(abs(x - a) < 62 and b - 105 < y < b + 15 for a, b in VISAGES): continue
    n += 1
    w(f'<rect x="{x}" y="{y}" width="{random.choice([8,12])}" height="{random.choice([8,18])}" rx="3" fill="{random.choice(["#ffe14d","#4fd8d0","#ff6fb5","#fff","#7cf29a"])}" transform="rotate({random.randint(0,90)} {x} {y})" opacity=".9"/>')
w('<g font-family="Bri" font-weight="800" font-size="128" text-anchor="middle" transform="rotate(-3 1950 320)" letter-spacing="-2"><text x="1950" y="334" stroke="#3a0f7d" stroke-width="30" stroke-linejoin="round" fill="#3a0f7d">LUNDIZ</text><text x="1950" y="326" fill="url(#titre)">LUNDIZ</text></g>')
w('</g><path d="M1500 202 q0 -26 26 -26 h360 l-240 452 h-120 q-26 0 -26 -26z" fill="#fff" opacity=".05"/>')
for k,a in enumerate(PERSOS): D.bouge('saute',[14,34,12,18][k],[1.9,1.5,2.3,2][k]); perso(*a); D.pose()
# guirlande
w('<path d="M0 40 Q320 130 640 46 T1280 50 T1920 44 T2560 40" fill="none" stroke="#0b0418" stroke-width="5"/>')
for i in range(26):
    t=i/25; x=2560*t; k=(x%1280)/640; y=44+ (42*math.sin(math.pi*(k%1)) if k<1 else -26*math.sin(math.pi*(k%1)))
    c=["#ffc857","#ff6fb5","#4fd8d0","#b58bff"][i%4]; w(f'<circle cx="{x:.0f}" cy="{y+14:.0f}" r="24" fill="{c}" opacity=".5" filter="url(#doux)"/><ellipse cx="{x:.0f}" cy="{y+14:.0f}" rx="9" ry="13" fill="{c}"/>')
# messages et coeurs
def coeur(x,y,s,c,op=1): w(f'<path transform="translate({x} {y}) scale({s})" d="M0 24 C-44 -6 -26 -40 0 -18 C26 -40 44 -6 0 24z" fill="{c}" opacity="{op}"/>')
def bulle(x,y,l,c,sens=1): w(f'<g transform="translate({x} {y})"><path d="M{20 if sens>0 else l-50} 56 l{-8 if sens>0 else 38} 32 l40 -30z" fill="{c}"/><rect width="{l}" height="64" rx="28" fill="{c}"/>')
bulle(1322,600,118,"#ffffff",-1); w(''.join(f'<circle cx="{32+i*27}" cy="32" r="8" fill="#8f4dff"/>' for i in range(3))+'</g>')
bulle(2436,250,104,"#ff6fb5"); w('</g>'); coeur(2488,284,.75,"#fff")
bulle(2440,440,96,"#4fd8d0"); w('<text x="48" y="46" font-family="Bri" font-weight="800" font-size="40" text-anchor="middle" fill="#0d2b3a">GG</text></g>')
for a in [(2470,390,.6,"#ff6fb5",.9),(2524,360,.4,"#ffc857",.8),(1448,560,.45,"#ff6fb5",.9),(1410,540,.3,"#b58bff",.9),(2508,560,.45,"#b58bff",.8)]: coeur(*a)
# amis de dos
def ami(x,y,peau,cheveux,pull,casque,genre):
    w(f'<g transform="translate({x} {y})">')
    w(f'<path d="M-122 250 q0 -128 74 -146 h96 q74 18 74 146z" fill="{pull}"/><path d="M-120 210 q8 -92 72 -106 h96 q64 14 72 106" fill="none" stroke="#ffc9ff" stroke-width="7" opacity=".55"/><path d="M-54 104 q54 62 108 0 l10 28 q-64 58 -128 0z" fill="#000" opacity=".22"/>')
    w(f'<rect x="-24" y="62" width="48" height="58" rx="20" fill="{peau}"/>')
    if genre=="long": w(f'<path d="M-70 0 q0 -74 70 -74 t70 74 q8 84 -8 150 q-62 26 -124 0 q-16 -66 -8 -150z" fill="{cheveux}"/><path d="M-30 -40 q-14 90 -6 184 M8 -46 q8 90 2 194 M40 -30 q10 90 0 170" stroke="#fff" stroke-width="4" opacity=".13" fill="none"/>')
    elif genre=="boucles":
        for a in range(0,360,30): w(f'<circle cx="{54*math.cos(math.radians(a)):.0f}" cy="{4+52*math.sin(math.radians(a)):.0f}" r="30" fill="{cheveux}"/>')
        w(f'<circle cy="4" r="56" fill="{cheveux}"/>'+''.join(f'<path d="M{a} {b} q10 -14 20 0" stroke="#fff" stroke-width="4" opacity=".16" fill="none"/>' for a,b in [(-40,-20),(4,-34),(-12,8),(24,2),(-44,30),(8,40)]))
    elif genre=="chignon": w(f'<circle cx="0" cy="-86" r="34" fill="{cheveux}"/><ellipse rx="66" ry="72" cy="2" fill="{cheveux}"/><path d="M-20 60 q20 -60 0 -120 M20 60 q-14 -60 0 -120" stroke="#fff" stroke-width="4" opacity=".15" fill="none"/><rect x="-24" y="-66" width="48" height="12" rx="6" fill="#ffc857"/>')
    else: w(f'<ellipse cx="-64" cy="14" rx="12" ry="18" fill="{peau}"/><ellipse cx="64" cy="14" rx="12" ry="18" fill="{peau}"/><path d="M-64 20 q-6 -94 64 -94 t64 94 q-4 46 -30 54 h-68 q-26 -8 -30 -54z" fill="{cheveux}"/><path d="M-30 74 q30 -16 60 0" stroke="{peau}" stroke-width="10" fill="none"/>')
    w(f'<path d="M-72 14 q-8 -100 72 -100 t72 100" fill="none" stroke="#190a2e" stroke-width="17"/><path d="M-62 -34 q18 -46 62 -46 t62 46" fill="none" stroke="#e6b3ff" stroke-width="5" opacity=".8"/>')
    for s in (-1,1): w(f'<rect x="{-90 if s<0 else 58}" y="-14" width="32" height="62" rx="15" fill="#190a2e"/><rect x="{-94 if s<0 else 84}" y="-2" width="10" height="38" rx="5" fill="{casque}"/><rect x="{-98 if s<0 else 80}" y="-6" width="18" height="46" rx="9" fill="{casque}" opacity=".45" filter="url(#doux)"/>')
    w('</g>')
# bras levé avec manette
D.bouge('balance',3,2.2,pivot=(2352,800))
w('<path d="M2352 800 q74 -60 66 -172" stroke="#ff7a45" stroke-width="56" fill="none" stroke-linecap="round"/><circle cx="2418" cy="612" r="28" fill="#e9a67e"/><g transform="translate(2414 566) rotate(-14)"><path d="M-62 -26 q62 -18 124 0 q22 52 12 72 q-22 16 -44 -18 h-60 q-22 34 -44 18 q-10 -20 12 -72z" fill="#f7f2ff"/><path d="M-40 -8 v24 M-52 4 h24" stroke="#6a2ee0" stroke-width="8" stroke-linecap="round"/><circle cx="34" cy="-4" r="7" fill="#ff5c9e"/><circle cx="48" cy="10" r="7" fill="#4fd8d0"/></g>')
D.pose()
for a in [(1560,680,"#f0bd97","#2b1230","#2fae9f","#4fd8d0","court"), (1820,664,"#8a5638","#1c0d18","#ffb52e","#ffc857","boucles"), (2070,676,"#f2c3a4","#c2417c","#6e4bff","#ff6fb5","long"), (2300,668,"#e9a67e","#6b341c","#ff7a45","#8fe0ff","chignon")]: D.bouge('balance',1.8,3.1,pivot=(a[0],a[1]+220)); ami(*a); D.pose()
D.bouge('fixe')
# canapé
w('<path d="M1370 880 v-66 q0 -44 44 -44 h1060 q44 0 44 44 v66z" fill="url(#canape)"/><path d="M1400 776 h1088" stroke="#d9a6ff" stroke-width="6" stroke-linecap="round" opacity=".55"/><path d="M1745 780 v100 M2130 780 v100" stroke="#120624" stroke-width="6" opacity=".6"/><path d="M1300 880 v-70 q0 -52 52 -52 t52 52 v70z M2484 880 v-70 q0 -52 52 -52 t52 52 v70z" fill="#4a2380"/>')
D.pose(); D.effet('montee',1300,2540,60,640,'#ff8fd0',10,9,6)
D.sauver(sys.argv[1])
