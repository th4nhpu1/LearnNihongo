"""python build.py [Name ...]     build, render and check screens (all of screens/*.py if none given)
   python build.py --static [Name ...]   build and run the static checks only, no browser
   python build.py --fit [Name ...]      render, then set height= in screens/<Name>.py to fit the tallest state
   python build.py --canvas        copy each screen's height into project/canvas.json (run once, alone; also lays the boards out again so rows never overlap)
   Renders run in parallel: KARUTA_JOBS (default 4) browser runs at a time."""
import sys, os, io, re, json, glob, html, subprocess, importlib
from concurrent.futures import ThreadPoolExecutor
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


JOBS = max(1, int(os.environ.get("KARUTA_JOBS", "4")))
POOL = ThreadPoolExecutor(JOBS)


def render(name, s, state_name, state, height):
    """Screenshot and check one state; returns (key, findings)."""
    key = name + ("-" + state_name if state_name else "")
    path = os.path.join(kit.PREVIEW, key + ".html")
    io.open(path, "w", encoding="utf-8").write(preview_page(name, s, state))
    kit.shot(path, os.path.join(kit.PREVIEW, key + ".png"), 390, height)
    url = "file:///" + path.replace(os.sep, "/") + "?check"
    dom = kit.edge(url, 390, height, "--dump-dom").decode("utf-8", "replace")
    m = re.search(r'<pre id="report">(.*?)</pre>', dom, re.S)
    return key, (json.loads(html.unescape(m.group(1))) if m else ["NO REPORT (script error?)"])


def build(name, static=False):
    """Write project/<name>.dc.html and start its renders. Returns a function that waits, prints and
    returns (shots, height, fit, problems): fit is the height that holds every state, or None if unknown
    (nothing rendered, or a state gave NO REPORT)."""
    mod = importlib.import_module(name)
    s = mod.build()
    kit.write(name, s)
    height = int(re.search(r'class="app [^"]*" style="height: (\d+)px', s).group(1))
    problems = static_check(name, s)
    states = getattr(mod, "STATES", {"": {}})
    jobs = [] if static else [(st, POOL.submit(render, name, s, st, cfg, height)) for st, cfg in states.items()]

    def finish():
        shots, need, unknown = [], [], []
        for st, job in jobs:
            key, found = job.result()
            fits = height  # no CLIPPED or SLACK finding: this state fits the current height
            clipped = False
            for x in found:
                m = re.match(r"CLIPPED main needs (\d+)px", x)
                if m:  # wins over SLACK; rounded up to a multiple of 4, as SLACK is
                    fits, clipped = (height + int(m.group(1)) + 3) // 4 * 4, True
                m = re.match(r"SLACK (\d+)px", x)
                if m and not clipped: fits = height - int(m.group(1))
                if x.startswith("NO REPORT"): unknown.append(st or "default")
            need.append(fits)
            # slack in a shorter state is expected (the board is as tall as the tallest state), so it is not a problem
            problems.extend(f"[{st or 'default'}] {x}" for x in found if not x.startswith("SLACK"))
            shots.append((key, height))
        fit = max(need) if need and not unknown else None
        print(f"{name}: {len(jobs)} state(s) rendered, {len(problems)} problem(s)"
              + (f", fits in {fit}px (now {height}px)" if fit and fit != height else ""))
        for x in problems: print("   ", x)
        if "--fit" in sys.argv and unknown:
            print(f"{name}: --fit skipped, height unknown because of NO REPORT in: {', '.join(unknown)}")
        return shots, height, fit, problems
    return finish


def set_height(name, fit):
    """Rewrite the height= argument of kit.page(...) in screens/<name>.py."""
    path = os.path.join(BASE, "screens", name + ".py")
    src = io.open(path, encoding="utf-8").read()
    new, n = re.subn(r"(kit\.page\((?:[^()]|\([^()]*\))*?height=)\d+", lambda m: m.group(1) + str(fit), src, count=1)
    if n:
        io.open(path, "w", encoding="utf-8", newline="\n").write(new)
        print(f"{name}: height set to {fit}px")
    else:
        print(f"{name}: could not find height= in kit.page(...), set {fit}px by hand")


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
    # Lay the boards out again in canvas order, 4 to a row; each row starts below the tallest board above it
    order = [n for n in cv.get("order", []) if n in cv["boards"]] + [n for n in cv["boards"] if n not in cv.get("order", [])]
    y = 0
    for r in range(0, len(order), 4):
        row = [cv["boards"][n] for n in order[r:r + 4]]
        for i, b in enumerate(row):
            b["x"], b["y"] = i * (390 + 80), y
        y += max(b["h"] for b in row) + 130
    json.dump(cv, io.open(path, "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=1)
    print("canvas.json heights updated and rows laid out again without overlap")


if __name__ == "__main__":
    args = sys.argv[1:]
    flags = {a for a in args if a.startswith("--")}
    names = [a for a in args if not a.startswith("--")] or sorted(
        os.path.basename(f)[:-3] for f in glob.glob(os.path.join(BASE, "screens", "*.py")))
    if "--canvas" in flags:
        canvas()
    elif "--static" in flags:
        bad = sum(len(build(n, static=True)()[3]) for n in names)
        sys.exit(1 if bad else 0)
    else:
        os.makedirs(kit.PREVIEW, exist_ok=True)
        waits = [(n, build(n)) for n in names]  # all renders queue at once, JOBS at a time
        shots = []
        for n, wait in waits:
            got, height, fit, _ = wait()
            shots += got
            if "--fit" in flags and fit and fit != height:
                set_height(n, fit)
        POOL.shutdown()
        sheet("sheet-" + (names[0] if len(names) == 1 else "screens"), shots)
        if "--fit" in flags:
            print("heights changed: run python build.py again for fresh pictures, then --canvas")
