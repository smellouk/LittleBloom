#!/usr/bin/env python3
"""Convert an Android VectorDrawable back to SVG, for render-checking converted assets.

usage: vd2svg.py in.xml out.svg
"""
import sys
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"


def v(el, k, d=None):
    return el.attrib.get(A + k, d)


def color(c):
    c = c.lstrip("#")
    if len(c) == 8:
        return "#" + c[2:], int(c[:2], 16) / 255
    return "#" + c, 1.0


def walk(el, out):
    for c in el:
        if c.tag == "group":
            t = []
            if v(c, "translateX") or v(c, "translateY"):
                t.append("translate(%s %s)" % (v(c, "translateX", "0"), v(c, "translateY", "0")))
            if v(c, "rotation"):
                t.append("rotate(%s %s %s)" % (v(c, "rotation"), v(c, "pivotX", "0"), v(c, "pivotY", "0")))
            if v(c, "scaleX") or v(c, "scaleY"):
                t.append("scale(%s %s)" % (v(c, "scaleX", "1"), v(c, "scaleY", "1")))
            out.append('<g transform="%s">' % " ".join(t))
            walk(c, out)
            out.append("</g>")
        elif c.tag == "path":
            a = ['d="%s"' % v(c, "pathData")]
            fc = v(c, "fillColor")
            if fc:
                col, al = color(fc)
                a.append('fill="%s" fill-opacity="%s"' % (col, al * float(v(c, "fillAlpha", "1"))))
                if v(c, "fillType") == "evenOdd":
                    a.append('fill-rule="evenodd"')
            else:
                a.append('fill="none"')
            sc = v(c, "strokeColor")
            if sc:
                col, al = color(sc)
                a.append('stroke="%s" stroke-opacity="%s" stroke-width="%s" stroke-linecap="%s" stroke-linejoin="%s"'
                         % (col, al * float(v(c, "strokeAlpha", "1")), v(c, "strokeWidth", "0"),
                            v(c, "strokeLineCap", "butt"), v(c, "strokeLineJoin", "miter")))
            out.append("<path %s/>" % " ".join(a))
        else:
            raise SystemExit("unexpected element in VectorDrawable: " + c.tag)


def main():
    root = ET.parse(sys.argv[1]).getroot()
    out = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %s %s">'
           % (v(root, "viewportWidth"), v(root, "viewportHeight"))]
    walk(root, out)
    out.append("</svg>")
    open(sys.argv[2], "w").write("\n".join(out) + "\n")


if __name__ == "__main__":
    main()
