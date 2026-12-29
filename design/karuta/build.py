"""python build.py [Name ...]   build, render and check screens (all of screens/*.py if none given)
   python build.py --canvas      copy each screen's height into project/canvas.json (run once, alone)"""
import sys, os, io, re, json, glob, html, subprocess, importlib
from html.parser import HTMLParser

BASE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(BASE, "kit"), os.path.join(BASE, "screens")]
import kit
sys.stdout.reconfigure(encoding="utf-8")

KNOWN = ["Artboard-m7k4", "Main", "Path", "Lesson1", "Grammar", "Detail", "Write", "Speak", "Exercise", "Review",
         "HanViet", "Profile", "Reading", "Listening", "WordList", "ExamRoom", "ExamQuestion", "ExamResult"]
VOID = {"meta", "link", "br", "img", "input", "hr"}


class Tags(HTMLParser):
    def __init__(self):
        super().__init__(); self.st = []; self.bad = []

    def handle_starttag(self, t, a):
        if t not in VOID: self.st.append(t)

    def handle_startendtag(self, t, a):
        pass

    def handle_endtag(self, t):
        if t in VOID: return
        if not self.st or self.st[-1] != t: self.bad.append((t, self.st[-3:]))
        else: self.st.pop()


def static_check(name, s):
    out = []
    p = Tags(); p.feed(s)
    if p.bad or p.st: out.append(f"TAGS {p.bad[:2]} unclosed={p.st[-4:]}")
    for link in set(re.findall(r'href="([\w-]+)\.dc\.html"', s)):
        if link not in KNOWN: out.append(f"BROKEN LINK {link}.dc.html")
    tpl = s.split("<x-dc>")[1].split("</x-dc>")[0].split("</helmet>")[1]
    for h in re.findall(r"\{\{(.*?)\}\}", tpl):
        if not re.fullmatch(r"\s*[\w$.]+\s*", h): out.append(f"BAD HOLE {{{{{h}}}}}")
    if re.search("[\U0001F000-\U0001FAFF\u2600-\u27BF]", s): out.append("EMOJI or symbol glyph")
    return out


def preview_page(name, s, state):
    tpl = s.split("<x-dc>")[1].split("</x-dc>")[0]
    head = tpl.split("<helmet>")[1].split("</helmet>")[0]
    attr, rest = s.split("data-dc-script data-props='", 1)[1].split("'>\n", 1)
    logic = rest.split("</script>")[0]
    props = {k: v["default"] for k, v in json.loads(html.unescape(attr)).items() if not k.startswith("$")}
    props.update(state.get("props", {}))
    cfg = json.dumps({"props": props, "state": state.get("state", {})}, ensure_ascii=False)
    js = io.open(os.path.join(BASE, "preview.js"), encoding="utf-8").read()
    return (f'<!doctype html><html lang="vi"><head><meta charset="utf-8">{head}</head><body><div id="root"></div>'
            f'<template id="tpl">{tpl}</template><script type="text/x-logic" id="logic">{logic}</script>'
            f"<script>window.__preview={cfg}</script><script>{js}</script></body></html>")


def build(name):
    mod = importlib.import_module(name)
    s = mod.build()
    kit.write(name, s)
    height = int(re.search(r'class="app [^"]*" style="height: (\d+)px', s).group(1))
    problems = static_check(name, s)
    shots = []
    for state_name, state in getattr(mod, "STATES", {"": {}}).items():
        key = name + ("-" + state_name if state_name else "")
        path = os.path.join(kit.PREVIEW, key + ".html")
        io.open(path, "w", encoding="utf-8").write(preview_page(name, s, state))
        png = os.path.join(kit.PREVIEW, key + ".png")
        kit.shot(path, png, 390, height)
        url = "file:///" + path.replace(os.sep, "/") + "?check"
        dom = kit.edge(url, 390, height, "--dump-dom").decode("utf-8", "replace")
        m = re.search(r'<pre id="report">(.*?)</pre>', dom, re.S)
        found = json.loads(html.unescape(m.group(1))) if m else ["NO REPORT (script error?)"]
        problems += [f"[{state_name or 'default'}] {x}" for x in found]
        shots.append((key, height))
    print(f"{name}: {len(shots)} state(s), {len(problems)} problem(s)")
    for x in problems: print("   ", x)
    return shots


def sheet(out, shots, cols=4):
    rows = [shots[i:i + cols] for i in range(0, len(shots), cols)]
    body = "".join('<div style="display:flex;gap:20px;align-items:flex-start;margin-bottom:20px">' + "".join(
        f'<figure style="margin:0;width:390px"><figcaption style="font:700 16px/28px sans-serif">{k}</figcaption><img src="{k}.png" width="390" height="{h}" style="display:block"></figure>'
        for k, h in r) + "</div>" for r in rows)
    w = cols * 410 + 20
    h = sum(max(h for _, h in r) + 48 for r in rows) + 40
    kit.shot_html(out, f'<body style="margin:0;padding:20px;background:#6B7284;color:#fff">{body}', w, h)
    print("sheet:", os.path.join(kit.PREVIEW, out + ".png"))


def canvas():
    path = os.path.join(kit.PROJECT, "canvas.json")
    cv = json.load(io.open(path, encoding="utf-8"))
    for f in glob.glob(os.path.join(kit.PROJECT, "*.dc.html")):
        h = re.search(r'class="app [^"]*" style="height: (\d+)px', io.open(f, encoding="utf-8").read())
        b = cv["boards"].get(os.path.basename(f))
        if h and b: b["h"] = int(h.group(1))
    json.dump(cv, io.open(path, "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=1)
    print("canvas.json heights updated; check that rows do not overlap")


if __name__ == "__main__":
    if "--canvas" in sys.argv:
        canvas()
    else:
        os.makedirs(kit.PREVIEW, exist_ok=True)
        names = sys.argv[1:] or sorted(os.path.basename(f)[:-3] for f in glob.glob(os.path.join(BASE, "screens", "*.py")))
        shots = [x for n in names for x in build(n)]
        sheet("sheet-" + (names[0] if len(names) == 1 else "screens"), shots)
