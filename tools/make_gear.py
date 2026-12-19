# Uso: python3 tools/make_gear.py app/src/main/res/drawable/ic_gear.xml
import math, sys
out = sys.argv[1]
cx = cy = 12.0
r_root, r_tip, r_hole = 7.4, 10.2, 3.5
teeth = 8
hw_root, hw_tip = math.radians(11.5), math.radians(7.0)
pts = []
for i in range(teeth):
    c = math.radians(360.0 / teeth * i)
    for r, a in ((r_root, c - hw_root), (r_tip, c - hw_tip), (r_tip, c + hw_tip), (r_root, c + hw_root)):
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
d = "M" + " L".join("%.2f,%.2f" % p for p in pts) + " Z"
d += " M%.2f,%.2f a%.2f,%.2f 0 1,0 %.2f,0 a%.2f,%.2f 0 1,0 %.2f,0 Z" % (
    cx - r_hole, cy, r_hole, r_hole, 2 * r_hole, r_hole, r_hole, -2 * r_hole)
xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Engranaje (opciones). Generado con tools/make_gear.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="@color/z_green"
        android:fillType="evenOdd"
        android:pathData="{d}" />
</vector>
'''
open(out, "w").write(xml)
print("ok")
