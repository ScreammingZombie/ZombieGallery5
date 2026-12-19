import math
import random
import sys
from PIL import Image, ImageDraw, ImageFilter

OUT = sys.argv[1]  # carpeta res
PREVIEW = sys.argv[2]  # ruta del png de vista previa

S = 2048  # lienzo grande, se achica despues
C = S // 2
random.seed(7)


def circle(d, cx, cy, r, fill=None, outline=None, width=0):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=fill, outline=outline, width=width)


fg = Image.new("RGBA", (S, S), (0, 0, 0, 0))

# Resplandor verde detras del lente
glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
gd = ImageDraw.Draw(glow)
circle(gd, C, C, int(S * 0.34), fill=(126, 211, 33, 150))
glow = glow.filter(ImageFilter.GaussianBlur(90))
fg = Image.alpha_composite(fg, glow)

d = ImageDraw.Draw(fg)

R = int(S * 0.29)  # radio del lente (queda dentro de la zona segura del icono)

# Anillo exterior del lente
circle(d, C, C, R, fill=(24, 31, 22, 255), outline=(126, 211, 33, 255), width=int(S * 0.014))
circle(d, C, C, int(R * 0.88), fill=(12, 17, 11, 255), outline=(46, 90, 28, 255), width=int(S * 0.008))

# Marcas del anillo (como los numeros de un lente)
for i in range(36):
    a = math.radians(i * 10)
    r1 = R * 0.93
    r2 = R * (0.97 if i % 3 else 0.99)
    d.line(
        [C + r1 * math.cos(a), C + r1 * math.sin(a), C + r2 * math.cos(a), C + r2 * math.sin(a)],
        fill=(90, 140, 50, 255),
        width=int(S * 0.004),
    )

# Ojo: esclera enfermiza
er = int(R * 0.72)
circle(d, C, C, er, fill=(217, 230, 168, 255))

# Sombra en el borde del ojo
shade = Image.new("RGBA", (S, S), (0, 0, 0, 0))
sd = ImageDraw.Draw(shade)
circle(sd, C, C, er, fill=(0, 0, 0, 0), outline=(60, 80, 20, 200), width=int(S * 0.03))
shade = shade.filter(ImageFilter.GaussianBlur(22))
mask = Image.new("L", (S, S), 0)
ImageDraw.Draw(mask).ellipse([C - er, C - er, C + er, C + er], fill=255)
shade.putalpha(Image.composite(shade.getchannel("A"), Image.new("L", (S, S), 0), mask))
fg = Image.alpha_composite(fg, shade)
d = ImageDraw.Draw(fg)

# Venitas rojas
veins = Image.new("RGBA", (S, S), (0, 0, 0, 0))
vd = ImageDraw.Draw(veins)


def vein(x, y, ang, length, w, depth=0):
    pts = [(x, y)]
    steps = 8
    for _ in range(steps):
        ang += random.uniform(-0.35, 0.35)
        x += math.cos(ang) * length / steps
        y += math.sin(ang) * length / steps
        pts.append((x, y))
    vd.line(pts, fill=(176, 36, 30, 230), width=max(3, int(w)), joint="curve")
    if depth < 2:
        for k in (3, 5):
            if random.random() < 0.8:
                vein(
                    pts[k][0], pts[k][1],
                    ang + random.choice([-1, 1]) * random.uniform(0.5, 0.9),
                    length * 0.45, w * 0.65, depth + 1,
                )


for i in range(16):
    a = math.radians(i * 22.5 + random.uniform(-8, 8))
    sx = C + er * 0.97 * math.cos(a)
    sy = C + er * 0.97 * math.sin(a)
    vein(sx, sy, a + math.pi, er * random.uniform(0.35, 0.6), S * 0.007)

vmask = Image.new("L", (S, S), 0)
ImageDraw.Draw(vmask).ellipse([C - er, C - er, C + er, C + er], fill=255)
veins.putalpha(Image.composite(veins.getchannel("A"), Image.new("L", (S, S), 0), vmask))
fg = Image.alpha_composite(fg, veins)
d = ImageDraw.Draw(fg)

# Iris verde zombie
ir = int(er * 0.50)
circle(d, C, C, ir, fill=(107, 181, 42, 255), outline=(46, 90, 28, 255), width=int(S * 0.012))
for i in range(40):
    a = math.radians(i * 9)
    d.line(
        [C + ir * 0.45 * math.cos(a), C + ir * 0.45 * math.sin(a),
         C + ir * 0.95 * math.cos(a), C + ir * 0.95 * math.sin(a)],
        fill=(150, 215, 70, 200) if i % 2 else (60, 120, 30, 200),
        width=int(S * 0.004),
    )

# Pupila (rendija vertical)
pw = int(ir * 0.22)
ph = int(ir * 0.62)
d.ellipse([C - pw, C - ph, C + pw, C + ph], fill=(6, 8, 6, 255))

# Brillo
circle(d, C - int(ir * 0.35), C - int(ir * 0.38), int(ir * 0.14), fill=(255, 255, 240, 255))
circle(d, C + int(ir * 0.25), C + int(ir * 0.30), int(ir * 0.06), fill=(255, 255, 240, 200))

# Reflejo del vidrio del lente (arco blanco)
refl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
rd = ImageDraw.Draw(refl)
rd.arc([C - R * 0.84, C - R * 0.84, C + R * 0.84, C + R * 0.84], 200, 250, fill=(255, 255, 255, 120), width=int(S * 0.012))
refl = refl.filter(ImageFilter.GaussianBlur(4))
fg = Image.alpha_composite(fg, refl)
d = ImageDraw.Draw(fg)

# Puntadas de zombie sobre el anillo (costura a la derecha)
sx0 = C + int(R * 0.93)
d.line([sx0, C - int(R * 0.30), sx0, C + int(R * 0.30)], fill=(10, 12, 10, 255), width=int(S * 0.010))
for k in range(-3, 4):
    y = C + int(R * 0.09 * k)
    d.line([sx0 - int(S * 0.018), y - int(S * 0.012), sx0 + int(S * 0.018), y + int(S * 0.012)],
           fill=(10, 12, 10, 255), width=int(S * 0.008))
    d.line([sx0 - int(S * 0.018), y + int(S * 0.012), sx0 + int(S * 0.018), y - int(S * 0.012)],
           fill=(10, 12, 10, 255), width=int(S * 0.008))

# ---- Guardar los mipmaps del icono adaptativo (108dp) ----
sizes = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
for name, px in sizes.items():
    im = fg.resize((px, px), Image.LANCZOS)
    im.save(f"{OUT}/mipmap-{name}/ic_launcher_foreground.png")

# ---- Vista previa con fondo y mascara redonda ----
P = 512
bg = Image.new("RGBA", (S, S), (10, 15, 10, 255))
bg = Image.alpha_composite(bg, fg)
prev = bg.resize((P, P), Image.LANCZOS)
m = Image.new("L", (P, P), 0)
ImageDraw.Draw(m).rounded_rectangle([0, 0, P, P], radius=int(P * 0.22), fill=255)
out = Image.new("RGBA", (P, P), (0, 0, 0, 0))
out.paste(prev, (0, 0), m)
out.save(PREVIEW)
print("listo")
