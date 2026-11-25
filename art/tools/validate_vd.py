#!/usr/bin/env python3
"""Checks that generated VectorDrawables only use <vector>, <group> and <path> with a small,
portable attribute set (Android + Compose Multiplatform resources). Run from the repo root."""
import glob
import sys
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
ALLOWED = {"pathData", "fillColor", "strokeColor", "strokeWidth", "fillAlpha", "strokeAlpha",
           "fillType", "strokeLineCap", "strokeLineJoin", "translateX", "translateY", "scaleX",
           "scaleY", "rotation", "pivotX", "pivotY"}
files = (glob.glob("core/designsystem/src/commonMain/composeResources/drawable/illus_*.xml")
         + glob.glob("androidApp/src/main/res/drawable/ic_launcher_*.xml"))
bad = 0
for f in sorted(files):
    root = ET.parse(f).getroot()
    problems = [] if root.tag == "vector" else ["root is " + root.tag]
    count = 0
    for e in root.iter():
        if e is root:
            continue
        count += 1
        if e.tag not in ("path", "group"):
            problems.append("element " + e.tag)
        extra = {k.replace(A, "") for k in e.attrib} - ALLOWED
        if extra:
            problems.append("attrs %s" % sorted(extra))
    print("%-36s %3d elements %s" % (f.split("/")[-1], count, "; ".join(problems) or "OK"))
    bad += bool(problems)
sys.exit(1 if bad else 0)
