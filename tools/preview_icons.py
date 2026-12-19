# Uso: python3 tools/preview_icons.py salida.png   (dibuja los iconos vectoriales; necesita Playwright)
import re
import sys
import xml.etree.ElementTree as ET
from playwright.sync_api import sync_playwright

import os
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
OUT = sys.argv[1]
A = "{http://schemas.android.com/apk/res/android}"

colors = {}
for el in ET.parse(RES + "/values/colors.xml").getroot():
    colors[el.get("name")] = el.text.strip()


def argb(c):
    c = c.strip()
    if len(c) == 9:  # #AARRGGBB
        a = int(c[1:3], 16) / 255.0
        return "rgba(%d,%d,%d,%.3f)" % (int(c[3:5], 16), int(c[5:7], 16), int(c[7:9], 16), a)
    return c


def color(ref, activated):
    if ref is None:
        return "none"
    if ref.startswith("@color/"):
        name = ref[7:]
        try:
            root = ET.parse(f"{RES}/color/{name}.xml").getroot()
            for it in root:
                st = it.get(A + "state_activated")
                if st == "true" and activated:
                    return color(it.get(A + "color"), activated)
                if st is None:
                    return color(it.get(A + "color"), activated)
            return "none"
        except FileNotFoundError:
            return argb(colors[name])
    return argb(ref)


def to_svg(path, activated=False):
    root = ET.parse(path).getroot()
    vw = float(root.get(A + "viewportWidth"))
    vh = float(root.get(A + "viewportHeight"))
    parts = []
    for p in root.iter("path"):
        fill = color(p.get(A + "fillColor"), activated)
        stroke = color(p.get(A + "strokeColor"), activated)
        sw = p.get(A + "strokeWidth", "0")
        cap = p.get(A + "strokeLineCap", "butt")
        join = p.get(A + "strokeLineJoin", "miter")
        rule = "evenodd" if p.get(A + "fillType") == "evenOdd" else "nonzero"
        parts.append(
            f'<path d="{p.get(A + "pathData")}" fill="{fill}" fill-rule="{rule}" stroke="{stroke}" '
            f'stroke-width="{sw}" stroke-linecap="{cap}" stroke-linejoin="{join}"/>'
        )
    return vw, vh, "".join(parts)


icons = [
    ("ic_order", False), ("ic_order", True), ("ic_gear", False), ("ic_close", False),
    ("ic_shield", False), ("ic_shield_off", False), ("ic_trash", False), ("ic_info", False),
    ("ic_share", False), ("ic_edit", False), ("ic_move", False), ("ic_copy", False),
]
cells = []
for name, act in icons:
    vw, vh, body = to_svg(f"{RES}/drawable/{name}.xml", act)
    label = name + (" (invertido)" if act else "")
    small = f'<svg width="{vw * 28 / 24:.0f}" height="{vh * 28 / 24:.0f}" viewBox="0 0 {vw} {vh}">{body}</svg>'
    big = f'<svg width="{vw * 5:.0f}" height="{vh * 5:.0f}" viewBox="0 0 {vw} {vh}">{body}</svg>'
    cells.append(
        f'<div class="c"><div class="b">{small}</div><div class="b2">{big}</div><div class="l">{label}</div></div>'
    )

html = f"""<html><body style="margin:0;background:#0A0F0A;font-family:sans-serif">
<style>
.g{{display:grid;grid-template-columns:repeat(4,200px);gap:10px;padding:10px}}
.c{{background:#0A0F0A;border:1px solid #2E5A1C;padding:8px;text-align:center}}
.b{{display:inline-block;background:#1B2A19;border:1.5px solid #7ED321;border-radius:8px;padding:6px;margin-bottom:6px}}
.b2{{background:#1B2A19;padding:6px}}
.l{{color:#7A8F70;font-size:12px;margin-top:4px}}
</style><div class="g">{''.join(cells)}</div></body></html>"""

with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={"width": 880, "height": 700}, device_scale_factor=1)
    pg.set_content(html)
    pg.screenshot(path=OUT, full_page=True)
    b.close()
print("listo")
