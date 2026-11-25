#!/usr/bin/env python3
"""Minimal SVG -> Android VectorDrawable converter for Little Bloom art.

Supports: svg(viewBox), g (translate/scale/rotate transforms, inherited presentation attrs),
path, circle, ellipse, rect (rx/ry), line, polyline, polygon.
Rejects anything else (filters, masks, gradients, text, ...).

usage: svg2vd.py in.svg out.xml [--width-dp N] [--height-dp N]
"""
import re
import sys
import xml.etree.ElementTree as ET

NS = "{http://www.w3.org/2000/svg}"
INHERIT = ["fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin",
           "fill-opacity", "stroke-opacity", "fill-rule", "stroke-miterlimit"]
NAMED = {"black": "#000000", "white": "#FFFFFF", "none": "none"}


def num(v):
    return float(re.sub(r"[a-z%]+$", "", v.strip()))


def fmt(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def color(v):
    v = v.strip()
    v = NAMED.get(v.lower(), v)
    if v == "none":
        return None
    if re.fullmatch(r"#[0-9a-fA-F]{3}", v):
        v = "#" + "".join(c * 2 for c in v[1:])
    if not re.fullmatch(r"#[0-9a-fA-F]{6}", v):
        raise SystemExit("unsupported colour: %r" % v)
    return v.upper()


def style_attrs(el):
    d = dict(el.attrib)
    if "style" in d:
        for part in d.pop("style").split(";"):
            if ":" in part:
                k, v = part.split(":", 1)
                d[k.strip()] = v.strip()
    return d


def shape_to_path(tag, a):
    g = lambda k, dflt=0.0: num(a[k]) if k in a else dflt
    if tag == "path":
        return a["d"]
    if tag == "circle":
        cx, cy, r = g("cx"), g("cy"), g("r")
        return "M%s,%sa%s,%s 0,1 1,%s,0a%s,%s 0,1 1,%s,0Z" % (
            fmt(cx - r), fmt(cy), fmt(r), fmt(r), fmt(2 * r), fmt(r), fmt(r), fmt(-2 * r))
    if tag == "ellipse":
        cx, cy, rx, ry = g("cx"), g("cy"), g("rx"), g("ry")
        return "M%s,%sa%s,%s 0,1 1,%s,0a%s,%s 0,1 1,%s,0Z" % (
            fmt(cx - rx), fmt(cy), fmt(rx), fmt(ry), fmt(2 * rx), fmt(rx), fmt(ry), fmt(-2 * rx))
    if tag == "rect":
        x, y, w, h = g("x"), g("y"), g("width"), g("height")
        rx = g("rx", -1)
        ry = g("ry", -1)
        if rx < 0 and ry < 0:
            rx = ry = 0
        elif rx < 0:
            rx = ry
        elif ry < 0:
            ry = rx
        rx, ry = min(rx, w / 2), min(ry, h / 2)
        if rx == 0:
            return "M%s,%sh%sv%sh%sZ" % (fmt(x), fmt(y), fmt(w), fmt(h), fmt(-w))
        return ("M%s,%sh%sa%s,%s 0,0 1,%s,%sv%sa%s,%s 0,0 1,%s,%sh%sa%s,%s 0,0 1,%s,%sv%sa%s,%s 0,0 1,%s,%sZ"
                % (fmt(x + rx), fmt(y), fmt(w - 2 * rx), fmt(rx), fmt(ry), fmt(rx), fmt(ry),
                   fmt(h - 2 * ry), fmt(rx), fmt(ry), fmt(-rx), fmt(ry), fmt(-(w - 2 * rx)),
                   fmt(rx), fmt(ry), fmt(-rx), fmt(-ry), fmt(-(h - 2 * ry)), fmt(rx), fmt(ry),
                   fmt(rx), fmt(-ry)))
    if tag == "line":
        return "M%s,%sL%s,%s" % (fmt(g("x1")), fmt(g("y1")), fmt(g("x2")), fmt(g("y2")))
    if tag in ("polyline", "polygon"):
        pts = [float(p) for p in re.split(r"[\s,]+", a["points"].strip()) if p]
        pairs = ["%s,%s" % (fmt(pts[i]), fmt(pts[i + 1])) for i in range(0, len(pts), 2)]
        return "M" + "L".join(pairs) + ("Z" if tag == "polygon" else "")
    raise SystemExit("unsupported element: " + tag)


def parse_transform(t):
    out = {}
    for name, args in re.findall(r"(\w+)\s*\(([^)]*)\)", t or ""):
        v = [float(x) for x in re.split(r"[\s,]+", args.strip()) if x]
        if name == "translate":
            out["translateX"] = v[0]
            out["translateY"] = v[1] if len(v) > 1 else 0
        elif name == "scale":
            out["scaleX"] = v[0]
            out["scaleY"] = v[1] if len(v) > 1 else v[0]
        elif name == "rotate":
            out["rotation"] = v[0]
            if len(v) == 3:
                out["pivotX"], out["pivotY"] = v[1], v[2]
        else:
            raise SystemExit("unsupported transform: " + name)
    if len(re.findall(r"\w+\s*\(", t or "")) > 1:
        raise SystemExit("only one transform per element supported: " + t)
    return out


def emit(el, inherited, out, indent):
    tag = el.tag.replace(NS, "")
    a = style_attrs(el)
    eff = dict(inherited)
    for k in INHERIT:
        if k in a:
            eff[k] = a[k]
    op = float(a.get("opacity", 1)) * float(inherited.get("_opacity", 1))
    eff["_opacity"] = op
    pad = "    " * indent
    if tag in ("title", "desc", "metadata"):
        return
    if tag == "g":
        tr = parse_transform(a.get("transform"))
        if tr:
            attrs = "".join(' android:%s="%s"' % (k, fmt(v)) for k, v in tr.items())
            out.append("%s<group%s>" % (pad, attrs))
            for c in el:
                emit(c, eff, out, indent + 1)
            out.append("%s</group>" % pad)
        else:
            for c in el:
                emit(c, eff, out, indent)
        return
    if "transform" in a:
        tr = parse_transform(a["transform"])
        attrs = "".join(' android:%s="%s"' % (k, fmt(v)) for k, v in tr.items())
        out.append("%s<group%s>" % (pad, attrs))
        b = dict(el.attrib)
        b.pop("transform")
        clone = ET.Element(el.tag, b)
        emit(clone, inherited, out, indent + 1)
        out.append("%s</group>" % pad)
        return
    d = re.sub(r"\s+", " ", shape_to_path(tag, a)).strip()
    fill = color(eff.get("fill", "#000000"))
    stroke = color(eff["stroke"]) if "stroke" in eff else None
    if tag in ("line", "polyline"):
        fill = None if eff.get("fill", "none") == "none" or tag == "line" else fill
    attrs = ['android:pathData="%s"' % d]
    if fill:
        attrs.append('android:fillColor="%s"' % fill)
        fa = float(eff.get("fill-opacity", 1)) * op
        if fa < 1:
            attrs.append('android:fillAlpha="%s"' % fmt(fa))
        if eff.get("fill-rule") == "evenodd":
            attrs.append('android:fillType="evenOdd"')
    if stroke:
        attrs.append('android:strokeColor="%s"' % stroke)
        attrs.append('android:strokeWidth="%s"' % fmt(num(eff.get("stroke-width", "1"))))
        sa = float(eff.get("stroke-opacity", 1)) * op
        if sa < 1:
            attrs.append('android:strokeAlpha="%s"' % fmt(sa))
        cap = eff.get("stroke-linecap")
        if cap in ("round", "square"):
            attrs.append('android:strokeLineCap="%s"' % cap)
        join = eff.get("stroke-linejoin")
        if join in ("round", "bevel"):
            attrs.append('android:strokeLineJoin="%s"' % join)
    if not fill and not stroke:
        return
    out.append("%s<path\n%s    %s />" % (pad, pad, ("\n%s    " % pad).join(attrs)))


def main():
    src, dst = sys.argv[1], sys.argv[2]
    args = sys.argv[3:]
    root = ET.parse(src).getroot()
    vb = [float(x) for x in re.split(r"[\s,]+", root.attrib["viewBox"].strip())]
    if vb[0] != 0 or vb[1] != 0:
        raise SystemExit("viewBox must start at 0 0")
    w_dp = float(args[args.index("--width-dp") + 1]) if "--width-dp" in args else vb[2]
    h_dp = float(args[args.index("--height-dp") + 1]) if "--height-dp" in args else vb[3]
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<!-- Generated from art/%s by art/tools/svg2vd.py. Apache-2.0. Do not edit by hand. -->'
           % src.split("art/")[-1],
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="%sdp"' % fmt(w_dp),
           '    android:height="%sdp"' % fmt(h_dp),
           '    android:viewportWidth="%s"' % fmt(vb[2]),
           '    android:viewportHeight="%s">' % fmt(vb[3])]
    for c in root:
        emit(c, {}, out, 1)
    out.append("</vector>")
    open(dst, "w").write("\n".join(out) + "\n")


if __name__ == "__main__":
    main()
