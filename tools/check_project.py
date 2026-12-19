# Uso: python3 tools/check_project.py   (revisa XML, referencias a recursos y tipos de botones)
import glob
import os
import re
import xml.etree.ElementTree as ET

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main")
RES = BASE + "/res"
SRC = BASE + "/java/com/pvm/zombiegallery"

problems = []

# ---- Recursos existentes ----
drawables = {os.path.basename(f).rsplit(".", 1)[0] for f in glob.glob(RES + "/drawable/*")}
mipmaps = {os.path.basename(f).rsplit(".", 1)[0] for d in glob.glob(RES + "/mipmap-*") for f in glob.glob(d + "/*")}
colorfiles = {os.path.basename(f).rsplit(".", 1)[0] for f in glob.glob(RES + "/color/*")}
layouts = {os.path.basename(f).rsplit(".", 1)[0] for f in glob.glob(RES + "/layout/*")}
colors = set(re.findall(r'<color name="(\w+)"', open(RES + "/values/colors.xml").read()))
styles = set()
for f in glob.glob(RES + "/values/*.xml"):
    styles |= set(re.findall(r'<style name="([\w.]+)"', open(f).read()))
strings = set(re.findall(r'<string name="(\w+)"', open(RES + "/values/strings.xml").read()))

ids = {}
for f in glob.glob(RES + "/layout/*.xml"):
    root = ET.parse(f).getroot()
    for el in root.iter():
        i = el.get("{http://schemas.android.com/apk/res/android}id")
        if i and i.startswith("@+id/"):
            ids[i[5:]] = el.tag.split(".")[-1]

# ---- XML: @refs ----
for f in glob.glob(RES + "/**/*.xml", recursive=True) + [BASE + "/AndroidManifest.xml"]:
    txt = open(f).read()
    for kind, name in re.findall(r'@(drawable|color|style|mipmap|string|layout|xml)/([\w.]+)', txt):
        ok = {
            "drawable": name in drawables,
            "color": name in colors or name in colorfiles,
            "style": name in styles,
            "mipmap": name in mipmaps or name.startswith("ic_launcher"),
            "string": name in strings,
            "layout": name in layouts,
            "xml": os.path.exists(f"{RES}/xml/{name}.xml"),
        }[kind]
        if not ok:
            problems.append(f"{os.path.relpath(f, BASE)}: @{kind}/{name} no existe")
    for name in re.findall(r'@id/(\w+)', txt):
        if name not in ids:
            problems.append(f"{os.path.relpath(f, BASE)}: @id/{name} no existe")

# ---- Kotlin: R.xxx ----
for f in glob.glob(SRC + "/*.kt"):
    txt = open(f).read()
    for kind, name in re.findall(r'\bR\.(id|layout|color|drawable|style)\.(\w+)', txt):
        ok = {
            "id": name in ids or name == "content",
            "layout": name in layouts,
            "color": name in colors,
            "drawable": name in drawables,
            "style": name.replace("_", ".") in styles or name in styles,
        }[kind]
        if not ok:
            problems.append(f"{os.path.basename(f)}: R.{kind}.{name} no existe")

    # tipo de cada findViewById contra el layout
    decl = dict(re.findall(r'lateinit var (\w+): (\w+)', txt))
    for var, idn in re.findall(r'(\w+) = findViewById\(R\.id\.(\w+)\)', txt):
        want = decl.get(var)
        have = ids.get(idn)
        if want and have and want != have and want not in ("View",):
            problems.append(f"{os.path.basename(f)}: {var} es {want} pero en el layout {idn} es {have}")
    for gen, idn in re.findall(r'findViewById<(\w+)>\(R\.id\.(\w+)\)', txt):
        have = ids.get(idn)
        if have and gen != have and gen != "View":
            problems.append(f"{os.path.basename(f)}: findViewById<{gen}>({idn}) pero en el layout es {have}")

# ---- ids de layouts usados en Kotlin ----
print("PROBLEMAS:" if problems else "Sin problemas de referencias")
for p in problems:
    print(" -", p)
