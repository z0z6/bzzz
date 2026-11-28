"""Przenosi ikony z aplikacji Android (BeeIcons.kt) do wersji desktop (src/renderer/icons-bee.js)."""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(__file__))
from kotlin2json import tokenize, P, ROOT  # noqa: E402

SRC = os.path.join(ROOT, "app", "src", "main", "java", "pl", "bzzz", "app", "ui", "icons", "BeeIcons.kt")
OUT = os.path.join(ROOT, "desktop", "src", "renderer", "icons-bee.js")

CONSTS = {}


def circle(cx, cy, r):
    f = lambda v: ("%.3f" % v).rstrip("0").rstrip(".")
    return f"M{f(cx - r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx + r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx - r)} {f(cy)} Z"


def value(v):
    if isinstance(v, str):
        return v
    if isinstance(v, tuple) and v[0] == "CALL" and v[1] == "circle":
        return circle(*[float(a) for a in v[2]])
    if isinstance(v, tuple) and v[0] == "REF":
        return CONSTS[v[1]]
    raise ValueError(v)


def main():
    src = open(SRC, encoding="utf-8").read()
    for m in re.finditer(r'private const val (\w+) = "([^"]+)"', src):
        CONSTS[m.group(1)] = m.group(2)
    icons = {}
    for m in re.finditer(r"val (\w+): ImageVector by lazy \{\s*icon\(", src):
        name = m.group(1)
        start = m.end() - 1
        call = P(tokenize("icon" + src[start:])).expr()
        args, kwargs = call[2], call[3]
        paths = [value(a) for a in args[1:]]
        filled = [value(a) for a in kwargs.get("filled", ("CALL", "listOf", [], {}))[2]]
        sw = kwargs.get("stroke", 1.8)
        svg = "".join(f'<path d="{d}"/>' for d in paths) + "".join(f'<path d="{d}" fill="currentColor" stroke="none"/>' for d in filled)
        if sw != 1.8:
            svg = f'<g stroke-width="{sw}">{svg}</g>'
        icons["b" + name] = svg
    lines = ["'use strict';", "// Wygenerowano z BeeIcons.kt (desktop/tools/icons2js.py) – te same ikony co w Androidzie.",
             "Object.assign(window.ICONS, {"]
    lines += [f"  {k}: '{v}'," for k, v in icons.items()]
    lines[-1] = lines[-1].rstrip(",")
    lines.append("});")
    open(OUT, "w", encoding="utf-8").write("\n".join(lines) + "\n")
    print(f"OK: {len(icons)} ikon → {OUT}")


if __name__ == "__main__":
    main()
