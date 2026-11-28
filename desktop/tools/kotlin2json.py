"""
Przenosi treści z kodu aplikacji Android (Kotlin) do pliku JSON dla wersji desktop,
żeby obie wersje miały identyczną bazę wiedzy.

Użycie:  python3 desktop/tools/kotlin2json.py   (z katalogu głównego repozytorium)
Wynik:   desktop/src/shared/knowledge.json
"""
import json
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = os.path.join(ROOT, "app", "src", "main", "java", "pl", "bzzz", "app")
OUT = os.path.join(ROOT, "desktop", "src", "shared", "knowledge.json")


# ----------------------------------------------------------------- tokenizer
def tokenize(s):
    toks, i, n = [], 0, len(s)
    while i < n:
        c = s[i]
        if c.isspace():
            i += 1
        elif s.startswith("//", i):
            i = s.index("\n", i) if "\n" in s[i:] else n
        elif s.startswith("/*", i):
            i = s.index("*/", i) + 2
        elif s.startswith('"""', i):
            j = s.index('"""', i + 3)
            toks.append(("STR", s[i + 3:j]))
            i = j + 3
        elif c == '"':
            j, buf = i + 1, []
            while s[j] != '"':
                if s[j] == "\\":
                    nxt = s[j + 1]
                    buf.append({"n": "\n", "t": "\t", '"': '"', "\\": "\\", "$": "$"}.get(nxt, nxt))
                    j += 2
                else:
                    buf.append(s[j])
                    j += 1
            toks.append(("STR", "".join(buf)))
            i = j + 1
        elif c.isdigit() or (c == "-" and i + 1 < n and s[i + 1].isdigit() and toks and toks[-1][0] in ("OP", "KW")):
            m = re.match(r"-?\d+(\.\d+)?[fL]?", s[i:])
            raw = m.group(0).rstrip("fL")
            toks.append(("NUM", float(raw) if "." in raw else int(raw)))
            i += len(m.group(0))
        elif c.isalpha() or c == "_":
            m = re.match(r"[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*", s[i:])
            w = m.group(0)
            toks.append(("KW" if w in ("to", "else") else "ID", w))
            i += len(w)
        elif s.startswith("->", i):
            toks.append(("OP", "->"))
            i += 2
        else:
            toks.append(("OP", c))
            i += 1
    return toks


# --------------------------------------------------------------------- parser
class P:
    def __init__(self, toks, pos=0):
        self.t, self.i = toks, pos

    def peek(self, k=0):
        return self.t[self.i + k] if self.i + k < len(self.t) else ("EOF", None)

    def eat(self, kind=None, val=None):
        tok = self.peek()
        if (kind and tok[0] != kind) or (val is not None and tok[1] != val):
            raise SyntaxError(f"oczekiwano {kind} {val}, jest {tok}")
        self.i += 1
        return tok

    def expr(self):
        v = self.term()
        while self.peek() == ("OP", "+"):
            self.eat()
            v = v + self.term()
        if self.peek() == ("KW", "to"):
            self.eat()
            v = ("PAIR", v, self.expr())
        return v

    def term(self):
        k, v = self.peek()
        if k == "STR":
            self.eat()
            return v
        if k == "NUM":
            self.eat()
            return v
        if k == "ID":
            self.eat()
            if self.peek() == ("OP", "("):
                args, kwargs = self.args()
                return ("CALL", v, args, kwargs)
            if v in ("true", "false"):
                return v == "true"
            if v == "null":
                return None
            return ("REF", v)
        raise SyntaxError(f"nieoczekiwany token {self.peek()}")

    def args(self):
        self.eat("OP", "(")
        args, kwargs = [], {}
        while self.peek() != ("OP", ")"):
            if self.peek()[0] == "ID" and self.peek(1) == ("OP", "="):
                name = self.eat()[1]
                self.eat("OP", "=")
                kwargs[name] = self.expr()
            else:
                args.append(self.expr())
            if self.peek() == ("OP", ","):
                self.eat()
        self.eat("OP", ")")
        return args, kwargs


def ref(v):
    """DiseaseType.VARROA / VARROA → 'VARROA'"""
    return v[1].split(".")[-1] if isinstance(v, tuple) and v[0] == "REF" else v


def to_py(v):
    if isinstance(v, tuple):
        if v[0] == "CALL" and v[1] in ("listOf", "setOf"):
            return [to_py(a) for a in v[2]]
        if v[0] == "CALL" and v[1] == "mapOf":
            return {ref(p[1]): to_py(p[2]) for p in v[2]}
        if v[0] == "REF":
            return ref(v)
        if v[0] == "CALL":
            return {"_type": v[1], "args": [to_py(a) for a in v[2]], **{k: to_py(x) for k, x in v[3].items()}}
    return v


def parse_value_after(src, marker):
    i = src.index(marker) + len(marker)
    toks = tokenize(src[i:])
    return to_py(P(toks).expr())


def parse_when(src, fun_marker):
    """Zwraca {etykieta: wartość} z wyrażenia `when (x) { A, B -> expr ... }`."""
    i = src.index(fun_marker)
    j = src.index("{", src.index("when", i)) + 1
    depth, k = 1, j
    while depth:
        if src[k] == "{":
            depth += 1
        elif src[k] == "}":
            depth -= 1
        elif src[k] == '"':
            k += 1
            while src[k] != '"':
                k += 2 if src[k] == "\\" else 1
        k += 1
    toks = tokenize(src[j:k - 1])
    p, out = P(toks), {}
    while p.peek()[0] != "EOF":
        labels = []
        while p.peek() != ("OP", "->"):
            tok = p.eat()
            if tok[0] in ("ID", "KW"):
                labels.append(tok[1].split(".")[-1])
        p.eat("OP", "->")
        val = to_py(p.expr())
        for lab in labels:
            out[lab] = val
    return out


def read(rel):
    with open(os.path.join(SRC, rel), encoding="utf-8") as f:
        return f.read()


def main():
    models = read("data/Models.kt")
    # enum DiseaseType
    body = models[models.index("enum class DiseaseType"):]
    body = body[body.index("{") + 1: body.index(";")]
    diseases = []
    for m in re.finditer(r"(\w+)\(\"([^\"]*)\",\s*\"([^\"]*)\",\s*DiseaseCategory\.(\w+),\s*0x([0-9A-F]+),\s*(true|false)\)", body):
        diseases.append({
            "id": m.group(1), "shortName": m.group(2), "latin": m.group(3), "category": m.group(4),
            "color": "#" + m.group(5)[2:], "notifiable": m.group(6) == "true"})
    cats = dict(re.findall(r"(\w+)\(\"([^\"]+)\"\)", models[models.index("enum class DiseaseCategory"):models.index("enum class DiseaseType")]))

    know = read("data/Knowledge.kt")
    infos = parse_value_after(know, "val diseases: List<DiseaseInfo> = ")
    info_by = {}
    for d in infos:
        a = d["args"]
        info_by[a[0]] = {"summary": a[1], "symptoms": d["symptoms"], "prevention": d["prevention"],
                         "actions": d["actions"], "officialReport": d.get("officialReport")}
    for d in diseases:
        d.update(info_by[d["id"]])
    calendar = [{"month": c["args"][0], "name": c["args"][1], "focus": c["args"][2], "tasks": c["args"][3]}
                for c in parse_value_after(know, "val calendar: List<MonthTip> = ")]
    weather_advice = parse_when(know, "fun weatherAdvice")

    med = read("data/Medicines.kt")
    med_src = re.sub(r"(?<![\w.])V,", "setOf(DiseaseType.VARROA),", med)
    remedies = []
    for r in parse_value_after(med_src, "val all: List<Remedy> = "):
        a = r["args"]
        remedies.append({"name": a[0], "kind": a[1], "substance": a[2], "form": a[3], "targets": a[4],
                         "whenToUse": a[5], "notes": a[6], "organic": bool(r.get("organic", False))})
    kinds = dict(re.findall(r"(\w+)\(\"([^\"]+)\"\)", med[med.index("enum class RemedyKind"):med.index("data class Remedy")]))
    no_drug = parse_when(med, "fun noDrugNote")

    facts = [{"title": f["args"][0], "text": f["args"][1], "tag": f["args"][2]}
             for f in parse_value_after(read("data/Facts.kt"), "val all: List<Fact> = ")]
    links_src = read("data/Links.kt").replace("REGISTRY,", '"https://rejestry.ezdrowie.gov.pl/rpl/search/public",')
    links = [{"title": l["args"][0], "description": l["args"][1], "url": l["args"][2], "group": l["args"][3]}
             for l in parse_value_after(links_src, "val all: List<UsefulLink> = ")]

    sym = read("domain/SymptomChecker.kt")
    groups = []
    for g in parse_value_after(sym, "val groups: List<SymptomGroup> = "):
        groups.append({"title": g["args"][0], "hint": g["args"][1],
                       "items": [{"id": s["args"][0], "label": s["args"][1], "weights": s["args"][2]} for s in g["args"][2]]})
    tests = parse_when(sym, "fun confirmatoryTests")

    ai = read("data/AiDiagnosis.kt")
    system = ai[ai.index('val SYSTEM = """') + len('val SYSTEM = """'):]
    system = system[:system.index('""".trimIndent()')]
    lines = system.split("\n")
    indent = min(len(l) - len(l.lstrip()) for l in lines if l.strip())
    system = "\n".join(l[indent:] for l in lines).strip()

    out = {
        "_source": "Wygenerowano automatycznie z kodu Android (desktop/tools/kotlin2json.py) – nie edytuj ręcznie.",
        "categories": cats, "diseases": diseases, "calendar": calendar, "weatherAdvice": weather_advice,
        "remedyKinds": kinds, "remedies": remedies, "noDrugNote": no_drug, "facts": facts, "links": links,
        "symptomGroups": groups, "confirmatoryTests": tests, "aiSystemPrompt": system,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
    print(f"OK: {len(diseases)} chorób, {len(remedies)} środków, {len(facts)} ciekawostek, {len(links)} linków, "
          f"{sum(len(g['items']) for g in groups)} objawów, {len(weather_advice)} porad pogodowych → {OUT}")


if __name__ == "__main__":
    sys.exit(main())
