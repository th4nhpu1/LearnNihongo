"""Karuta kit. Every screen is a Python module in screens/ that imports this. See README.md."""
import io, os, json, math, subprocess, shutil, tempfile, unicodedata
from cat import cat, cat_group  # noqa: F401  (re-exported)
from hvwidth import W as _HVW, AVG as _HVAVG

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJECT = os.path.join(ROOT, "project")
PREVIEW = os.path.join(ROOT, "preview")
# Headless browser for screenshots and checks. Set KARUTA_BROWSER to override; otherwise the first one found.
_BROWSERS = [r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
             r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
             r"C:\Program Files\Google\Chrome\Application\chrome.exe",
             "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge",
             "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"]


def _find_browser():
    if os.environ.get("KARUTA_BROWSER"):
        return os.environ["KARUTA_BROWSER"]
    for b in _BROWSERS:
        if os.path.exists(b):
            return b
    for b in ("microsoft-edge", "google-chrome", "chromium", "chromium-browser"):
        if shutil.which(b):
            return shutil.which(b)
    return _BROWSERS[0]


EDGE = _find_browser()

# ---------------- tokens ----------------
INK = "#23304D"
INK_2 = "#3F4C6B"          # secondary text on white and light grounds
WHITE = "#FFFFFF"
CTA = "#C4311C"
DEEP = "#12663F"           # dark panel green
YELLOW = "#FFC93C"
GROUND = {"today": "#FFC93C", "path": "#9ADCF7", "exam": "#2E3A8C", "hanviet": "#FFA08A", "me": "#BDEBD3"}

# key: name, kana, border colour, light tint (focused-screen ground), text colour (>=4.5:1 on tint and white)
SKILLS = {
    "vocab":     ("Từ vựng",          "ご", "#1FA36B", "#E2F6EC", "#12663F"),
    "grammar":   ("Ngữ pháp",         "ぶ", "#2B6FE0", "#E4EEFD", "#1B4FA8"),
    "kanji":     ("Kanji",            "じ", "#E8452F", "#FDE7E3", "#AE2D19"),
    "exercise":  ("Bài tập ngữ pháp", "れ", "#4B4FC4", "#E8E9FA", "#3A3DA3"),
    "reading":   ("Đọc",              "よ", "#8A4FD0", "#F1E8FC", "#6A34AD"),
    "listening": ("Nghe",             "き", "#E57A00", "#FFEFD6", "#8A4700"),
    "speaking":  ("Nói",              "は", "#D93A7C", "#FCE6F0", "#A81F5D"),
    "writing":   ("Viết",             "か", "#0B8C93", "#DFF4F5", "#06666B"),
}

FONT_HEAD = "'Baloo 2', sans-serif"
FONT_BODY = "'Be Vietnam Pro', sans-serif"
FONT_JA = "'Klee One', serif"
FONTS = "https://fonts.googleapis.com/css2?family=Baloo+2:wght@700;800&family=Be+Vietnam+Pro:wght@400;500;600;700&family=Klee+One:wght@600&display=swap"
TYPE = {"display": 38, "title": 26, "section": 19, "body": 15, "small": 13, "hv": 12}
RADIUS = {"hero": 22, "medium": 18, "small": 14, "row": 16, "panel": 22, "button": 28}
SPACE = {"xs": 4, "s": 8, "m": 12, "l": 16, "xl": 20, "xxl": 28}
EDGE_W = {"hero": 12, "medium": 8, "small": 5, "row": 4}
EASE = "cubic-bezier(.16,1,.3,1)"

# ---------------- CSS ----------------
_skill_css = "".join(f".sk-{k}{{--edge:{v[2]};--tint:{v[3]};--tx:{v[4]}}}\n" for k, v in SKILLS.items())

CSS = """body{margin:0}
*{box-sizing:border-box}
::selection{background:#23304D;color:#fff}
a{color:#23304D;text-decoration:none}a:hover{color:#23304D}
.app{width:390px;position:relative;display:flex;flex-direction:column;overflow:hidden;color:#23304D;font:500 15px/1.45 'Be Vietnam Pro',sans-serif;font-variant-numeric:tabular-nums}
.main{flex:1;min-height:0;display:flex;flex-direction:column;padding:16px 20px 20px;gap:16px}
/* one phone frame: the board is 844px, main scrolls, what follows it stays pinned */
.main.scroll{overflow-y:auto;scrollbar-width:none;overscroll-behavior:contain}
.main.scroll::-webkit-scrollbar{display:none}
.main.scroll>*{flex-shrink:0}
.foot-bar{flex:none;position:relative;z-index:2;display:flex;flex-direction:column;gap:8px;padding:12px 20px 20px;background:inherit;box-shadow:0 -10px 14px -10px rgba(35,48,77,.45)}
.dark .foot-bar{box-shadow:0 -10px 14px -10px rgba(8,12,32,.8)}
.foot-bar+.nav{box-shadow:none}
.main.scroll+.nav{position:relative;z-index:2;box-shadow:0 -10px 14px -10px rgba(35,48,77,.45)}
h1,h2,h3,p{margin:0}
h1{font:800 30px/1.25 'Baloo 2',sans-serif;text-wrap:balance}
h1.display{font-size:38px;line-height:1.15}
h2{font:700 19px/1.3 'Baloo 2',sans-serif}
.num{font-family:'Baloo 2',sans-serif;font-weight:800}
.small{font-size:13px}.muted{color:#3F4C6B}.center{text-align:center}.push{margin-top:auto}
.ja{font-family:'Klee One',serif;font-weight:600}
button{font:inherit;color:inherit}
a:focus-visible,button:focus-visible,input:focus-visible{outline:3px solid #23304D;outline-offset:3px}
.dark,.dark a:focus-visible{color:#fff}.dark :focus-visible{outline-color:#FFC93C}
/* skills */
""" + _skill_css + """/* karuta card */
.card{position:relative;background:#fff;border:var(--w) solid var(--edge,#1FA36B);border-radius:var(--r);box-shadow:0 8px 18px -8px rgba(35,48,77,.45);color:#23304D;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}
.card.hero{--w:12px;--r:22px;--k:54px;padding:20px 12px}
.card.medium{--w:8px;--r:18px;--k:40px;padding:14px 10px}
.card.small{--w:5px;--r:14px;--k:30px;padding:10px 8px}
.kana{position:absolute;top:8px;right:8px;width:var(--k,34px);height:var(--k,34px);border-radius:50%;background:var(--edge,#1FA36B);color:#fff;display:grid;place-items:center;font:600 calc(var(--k,34px)*.56)/1 'Klee One',serif;padding-bottom:2px}
.sk-listening .kana{background:#C76A00}
.word{display:flex;justify-content:center;align-items:flex-start}
.word>span{display:flex;flex-direction:column;align-items:center;min-width:1em;padding:0 2px}
.word b{font:600 1em/1.2 'Klee One',serif}
.word>span:has(b:empty){display:none}
.word i{font:700 12px/1.4 'Be Vietnam Pro',sans-serif;font-style:normal;text-transform:uppercase;letter-spacing:.02em;white-space:nowrap;padding:0 3px}
.hero .word{font-size:88px}.hero .word i{font-size:19px;font-family:'Baloo 2',sans-serif;font-weight:800}
.medium .word{font-size:48px}.medium .word i{font-size:13px}
.small .word{font-size:30px}
.fold{position:relative;align-self:stretch;margin:auto -12px -20px;height:84px;background:#C9F0DD;border-top:4px solid var(--edge);border-radius:50% 50% 10px 10px/18px 18px 10px 10px;display:grid;place-items:center;font:600 13px 'Be Vietnam Pro',sans-serif;color:#12663F}
/* row */
.row{display:flex;align-items:center;gap:12px;width:100%;min-height:64px;padding:8px 12px 8px 14px;background:#fff;border:0;border-radius:16px;color:#23304D;text-align:left;font-size:15px;line-height:1.4}
.row.edged{border:4px solid var(--edge)}
.row .col{flex:1;min-width:0;display:flex;flex-direction:column}
.row .t{font:700 17px/1.3 'Baloo 2',sans-serif}
.row .kana{position:static;flex:none;--k:36px}
/* buttons */
.btn{display:flex;align-items:center;justify-content:center;gap:8px;flex:none;min-height:56px;padding:8px 22px;border:3px solid transparent;border-radius:28px;font:800 19px/1.2 'Baloo 2',sans-serif;cursor:pointer;text-align:center;transition:transform .15s cubic-bezier(.16,1,.3,1),filter .15s}
.btn:hover{filter:brightness(1.06)}.btn:active{transform:scale(.97)}
.btn.primary,a.btn.primary:hover{background:#C4311C;color:#fff}
.btn.secondary{background:#fff;color:#23304D;border-color:#23304D}
.btn.quiet{background:transparent;color:inherit;min-height:48px;font-size:16px;text-decoration:underline;text-underline-offset:4px}
.btn:disabled{background:#D9DEE8;color:#3F4C6B;border-color:#D9DEE8;cursor:default;transform:none;filter:none}
.icbtn{width:48px;height:48px;flex:none;display:grid;place-items:center;border:0;border-radius:24px;background:#fff;color:#23304D;padding:0;cursor:pointer;box-shadow:0 4px 10px -6px rgba(35,48,77,.5)}
/* choice */
.choice{display:flex;align-items:center;gap:12px;width:100%;min-height:58px;padding:8px 14px;background:#fff;border:3px solid #C3CADB;border-radius:18px;color:#23304D;font:600 16px/1.4 'Be Vietnam Pro',sans-serif;text-align:left;cursor:pointer;transition:transform .25s cubic-bezier(.16,1,.3,1)}
.choice .col{flex:1;min-width:0}
.choice .mark,.choice .state{display:none}
.choice .state{font:800 14px 'Baloo 2',sans-serif;white-space:nowrap}
.choice .mark{width:30px;height:30px;flex:none;border-radius:15px;place-items:center;color:#fff}
.choice.is-idle .mark-idle{display:grid;border:3px solid #6B7690}
.choice.is-selected{border-color:#23304D;background:#EEF1F8}.choice.is-selected .mark-selected{display:grid;background:#23304D}
.choice.is-correct{border-color:#12663F;background:#DDF4E8;animation:land .3s cubic-bezier(.16,1,.3,1) both}.choice.is-correct .mark-correct{display:grid;background:#12663F}
.choice.is-wrong{border-color:#AE2D19;background:#FDE7E3}.choice.is-wrong .mark-wrong{display:grid;background:#AE2D19}
.choice.is-selected .state-selected,.choice.is-correct .state-correct,.choice.is-wrong .state-wrong{display:block}
.choice.is-correct .state{color:#12663F}.choice.is-wrong .state{color:#AE2D19}
.choice:disabled{cursor:default;color:#23304D}
/* segmented, switch */
.seg{display:flex;gap:4px;padding:4px;background:#fff;border-radius:28px}
.seg button{flex:1;min-height:48px;border:0;border-radius:24px;background:transparent;font:700 16px 'Baloo 2',sans-serif;cursor:pointer;padding:0 8px}
.seg button[aria-pressed=true]{background:#23304D;color:#fff}
.swrow{display:flex;align-items:center;gap:12px;min-height:56px;cursor:pointer}
.swrow>span{flex:1}
.sw{appearance:none;-webkit-appearance:none;position:relative;flex:none;width:56px;height:34px;margin:0;border:3px solid #3F4C6B;border-radius:17px;background:#fff;cursor:pointer}
.sw::before{content:"";position:absolute;top:4px;left:4px;width:20px;height:20px;border-radius:10px;background:#3F4C6B;transition:transform .2s cubic-bezier(.16,1,.3,1)}
.sw:checked{background:#12663F;border-color:#12663F}.sw:checked::before{transform:translateX(22px);background:#fff}
/* progress: eight mini cards */
.pips{display:flex;gap:4px;align-items:center}
.pips i{width:16px;height:22px;border-radius:4px;border:2px solid #23304D;background:#fff}
.pips i.on{background:var(--edge,#1FA36B)}
/* top bar */
.topbar{display:flex;align-items:center;gap:12px;padding:12px 20px 0;flex:none}
.topbar .pips{flex:1;justify-content:center}.topbar .pips i{width:22px;height:28px;border-radius:5px}
.topbar .count{min-width:48px;text-align:right;font:800 18px 'Baloo 2',sans-serif}
/* bottom navigation */
.nav{flex:none;margin-top:auto;height:74px;background:#fff;display:grid;grid-template-columns:repeat(5,minmax(0,1fr))}
.nav a{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;font-size:11.5px;white-space:nowrap;color:#23304D}
.nav span.pill{width:56px;height:30px;border-radius:15px;display:grid;place-items:center}
.nav a[aria-current=page]{font-weight:700}.nav a[aria-current=page] .pill{background:#C9F0DD}
/* dialog */
.scrim{position:absolute;inset:0;z-index:20;background:rgba(21,28,48,.62);display:flex;align-items:center;justify-content:center;padding:24px}
.dialog{width:100%;background:#fff;border-radius:22px;padding:22px 20px 16px;display:flex;flex-direction:column;gap:12px;color:#23304D;animation:land .3s cubic-bezier(.16,1,.3,1) both}
/* Japanese sentences */
.jp{font:600 22px/2.4 'Klee One',serif}
.jp .k{position:relative;display:inline-block;height:48px;min-width:0;margin:0;padding:0;border:0;background:transparent;font:inherit;line-height:48px;vertical-align:baseline;cursor:pointer;border-radius:6px}
.jp .k::before{content:"";position:absolute;top:0;bottom:0;left:50%;width:100%;min-width:48px;transform:translateX(-50%)}
.jp .k .base{border-bottom:2px dotted #6B7690}
.jp .k .rt{position:absolute;left:50%;top:-3px;transform:translateX(-50%);font-size:12px;line-height:14px;white-space:nowrap;color:#1B4FA8;pointer-events:none}
.jp .k .rt.off{visibility:hidden}
.jp.hv{line-height:2.7}
/* room for the furigana above the first line and the Hán Việt under the last one; see README "Label spacing" */
.jp.hv:has(.k){padding-top:var(--hv-above,max(8px,calc(1em - 19px)))}
.jp.hv:has(.h){padding-bottom:var(--hv-below,8px)}
.jp .ch{position:relative;display:inline-block;text-align:center;line-height:48px}
.jp .h{position:absolute;left:50%;top:35px;transform:translateX(-50%);font:700 10px/12px 'Be Vietnam Pro',sans-serif;text-transform:uppercase;white-space:nowrap;color:#23304D}
.jp.hv .k .base{border-bottom:0}.jp.hv .k .ch>span:first-child{text-decoration:underline dotted #6B7690;text-underline-offset:5px;text-decoration-thickness:2px}
/* motion */
.flip{position:relative;perspective:1200px}
.flip-in{position:absolute;inset:0;transform-style:preserve-3d;transition:transform .7s cubic-bezier(.16,1,.3,1)}
.flip.on .flip-in{transform:rotateY(180deg)}
.face{position:absolute;inset:0;backface-visibility:hidden;-webkit-backface-visibility:hidden;transition:visibility 0s .2s}
.face.back{transform:rotateY(180deg);visibility:hidden}
.flip.on .face.back{visibility:visible}.flip.on .face.front{visibility:hidden}
.flip.on{animation:settle .7s cubic-bezier(.16,1,.3,1)}
.land{animation:land .3s cubic-bezier(.16,1,.3,1) both}
.deal{animation:deal .3s cubic-bezier(.16,1,.3,1) both}
.tilt{transform:rotate(-2.5deg) translateY(-3px);transition:transform .25s cubic-bezier(.16,1,.3,1)}
.fly-left{animation:flyl .26s ease-in forwards}.fly-down{animation:flyd .26s ease-in forwards}
.fly-up{animation:flyu .26s ease-in forwards}.fly-right{animation:flyr .26s ease-in forwards}
@keyframes settle{0%,55%{translate:0 0}75%{translate:0 -6px}100%{translate:0 0}}
@keyframes land{from{transform:translateY(-8px) rotate(-3deg)}to{transform:none}}
@keyframes deal{from{transform:translateY(16px) scale(.95);opacity:.4}to{transform:none;opacity:1}}
@keyframes flyl{to{transform:translate(-430px,20px) rotate(-18deg);opacity:0}}
@keyframes flyr{to{transform:translate(430px,20px) rotate(18deg);opacity:0}}
@keyframes flyd{to{transform:translate(0,420px) rotate(6deg);opacity:0}}
@keyframes flyu{to{transform:translate(0,-520px) rotate(-6deg);opacity:0}}
@media (prefers-reduced-motion:reduce){*,*::before,*::after{animation:none!important;transition:none!important}}
"""

# ---------------- icons (24 box, 2 stroke) ----------------
ICONS = {
    "today": '<rect x="4" y="5" width="16" height="15" rx="3"/><path d="M4 10h16M8 3v4M16 3v4M9 15l2 2 4-4"/>',
    "path": '<circle cx="6" cy="18" r="2.5"/><circle cx="18" cy="6" r="2.5"/><path d="M8.5 18H15a3 3 0 000-6H9a3 3 0 010-6h6.5"/>',
    "exam": '<path d="M6 3h9l4 4v14H6zM14 3v5h5M9 13h7M9 17h5"/>',
    "hanviet": '<path d="M12 6C9.5 4 6 4 3 5v14c3-1 6.5-1 9 1 2.5-2 6-2 9-1V5c-3-1-6.5-1-9 1zM12 6v14"/>',
    "user": '<circle cx="12" cy="8" r="4"/><path d="M4 21c1-9 15-9 16 0"/>',
    "close": '<path d="M6 6l12 12M18 6L6 18"/>',
    "back": '<path d="M15 5l-7 7 7 7"/>',
    "next": '<path d="M9 5l7 7-7 7"/>',
    "down": '<path d="M5 9l7 7 7-7"/>',
    "check": '<path d="M5 12.5l4.5 4.5L19 7"/>',
    "cross": '<path d="M7 7l10 10M17 7L7 17"/>',
    "dot": '<circle cx="12" cy="12" r="4" fill="currentColor"/>',
    "sound": '<path d="M4 9v6h4l5 4V5L8 9H4z"/><path d="M16.5 8.5a5 5 0 010 7M19 6a8.5 8.5 0 010 12"/>',
    "slow": '<path d="M4 9v6h4l5 4V5L8 9H4z"/><path d="M16.5 9.5a3.5 3.5 0 010 5"/>',
    "mic": '<rect x="9" y="3" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0014 0M12 18v3"/>',
    "play": '<path d="M8 5l11 7-11 7z"/>',
    "stop": '<rect x="6" y="6" width="12" height="12" rx="2"/>',
    "undo": '<path d="M9 6L4 11l5 5M4 11h10a5 5 0 010 10h-3"/>',
    "flag": '<path d="M6 21V4M6 5h11l-2 4 2 4H6"/>',
    "plus": '<path d="M12 5v14M5 12h14"/>',
    "minus": '<path d="M5 12h14"/>',
    "pen": '<path d="M4 20l1-5L16 4l4 4L9 19z"/>',
    "warn": '<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17v.5"/>',
    "replay": '<path d="M5 12a7 7 0 107-7H7M10 2L7 5l3 3"/>',
}


def icon(name, size=23, w=2):
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="{w}" '
            f'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none">{ICONS[name]}</svg>')


def _on(handler):
    return f' onClick="{{{{ {handler} }}}}"' if handler else ""


# ---------------- components ----------------
def kana(skill):
    return f'<span class="kana" lang="ja" aria-hidden="true">{SKILLS[skill][1]}</span>'


def word(chars):
    """chars: [(japanese, hanviet or None)]. Hán Việt sits under its own character."""
    return '<span class="word">' + "".join(
        f'<span><b lang="ja">{c}</b>' + (f'<i>{h}</i>' if h else '') + '</span>' for c, h in chars) + '</span>'


def card(size, skill, inner="", chars=None, fold=None, href=None, on=None, cls="", style="", label=None, badge=True):
    """Karuta card. size: hero | medium | small. fold: label of the flap hiding the reading (hero)."""
    tag = "a" if href else "button" if on else "div"
    attrs = f' href="{href}"' if href else ' type="button"' if on else ''
    if label:
        attrs += f' aria-label="{label}"'
    body = (word(chars) if chars else "") + inner + (f'<span class="fold">{fold}</span>' if fold else "")
    return (f'<{tag}{attrs}{_on(on)} class="card {size} sk-{skill} {cls}" style="{style}">'
            f'{kana(skill) if badge else ""}{body}</{tag}>')


def row(title, sub="", skill=None, right="", href=None, on=None, lead="", cls="", style=""):
    """List row. With a skill it becomes the row-size karuta card (4px edge, kana at the end)."""
    tag = "a" if href else "button" if on else "div"
    attrs = f' href="{href}"' if href else ' type="button"' if on else ''
    s = f'<span class="small muted">{sub}</span>' if sub else ""
    return (f'<{tag}{attrs}{_on(on)} class="row {f"edged sk-{skill}" if skill else ""} {cls}" style="{style}">{lead}'
            f'<span class="col"><span class="t">{title}</span>{s}</span>{right}{kana(skill) if skill else ""}</{tag}>')


def btn(label, kind="primary", href=None, on=None, icon_name=None, disabled=None, cls="", style=""):
    """kind: primary | secondary | quiet. disabled: hole name."""
    body = (icon(icon_name, 22, 2.2) if icon_name else "") + f"<span>{label}</span>"
    if href:
        return f'<a class="btn {kind} {cls}" href="{href}" style="{style}">{body}</a>'
    d = f' disabled="{{{{ {disabled} }}}}"' if disabled else ""
    return f'<button type="button" class="btn {kind} {cls}"{_on(on)}{d} style="{style}">{body}</button>'


def icbtn(icon_name, label, href=None, on=None, cls="", style=""):
    if href:
        return f'<a class="icbtn {cls}" href="{href}" aria-label="{label}" style="{style}">{icon(icon_name)}</a>'
    return f'<button type="button" class="icbtn {cls}"{_on(on)} aria-label="{label}" style="{style}">{icon(icon_name)}</button>'


def choice(text, state="idle", on=None, disabled=None):
    """state: idle | selected | correct | wrong, or a hole such as '{{ s0 }}'."""
    marks = "".join(f'<span class="mark mark-{k}" aria-hidden="true">{icon(i, 18, 3.2) if i else ""}</span>'
                    for k, i in (("idle", None), ("selected", "dot"), ("correct", "check"), ("wrong", "cross")))
    d = f' disabled="{{{{ {disabled} }}}}"' if disabled else ""
    return (f'<button type="button" class="choice is-{state}"{_on(on)}{d}>{marks}<span class="col">{text}</span>'
            '<span class="state state-selected">Đã chọn</span><span class="state state-correct">Đúng</span>'
            '<span class="state state-wrong">Sai</span></button>')


def segmented(items, label):
    """items: [(text, pressed, on)] where pressed is 'true'/'false' or a hole."""
    return f'<div class="seg" role="group" aria-label="{label}">' + "".join(
        f'<button type="button" aria-pressed="{p}"{_on(o)}>{t}</button>' for t, p, o in items) + "</div>"


def switch(text, checked, on):
    """checked and on are hole names."""
    return (f'<label class="swrow"><span>{text}</span><input type="checkbox" class="sw" role="switch" '
            f'checked="{{{{ {checked} }}}}" onChange="{{{{ {on} }}}}"></label>')


def pips(done, total=8, colors=None, label=None):
    """Static progress as eight mini cards. colors: optional skill keys, one per card."""
    on = round(done * 8 / total)
    cells = "".join(f'<i class="{"on " if i < on else ""}{"sk-" + colors[i] if colors else ""}"></i>' for i in range(8))
    return f'<span class="pips" role="img" aria-label="{label or f"{done} trên {total}"}">{cells}</span>'


def pips_live(hole="pips"):
    """Dynamic progress. renderVals returns {hole: kit-style list of {c:'on'|''}} (see screens/Review.py)."""
    return (f'<span class="pips" aria-hidden="true"><sc-for list="{{{{ {hole} }}}}" as="p" hint-placeholder-count="8">'
            '<i class="{{ p.c }}"></i></sc-for></span>')


def topbar(progress="", count="", close="Main.dc.html", label="Đóng", icon_name="close"):
    """Top bar of a focused task. progress: pips() or pips_live(); count: text or hole."""
    return (f'<header class="topbar">{icbtn(icon_name, label, href=close)}{progress or "<span style=\'flex: 1\'></span>"}'
            f'<span class="count">{count}</span></header>')


NAV = [("Main", "today", "Hôm nay"), ("Path", "path", "Lộ trình"), ("ExamRoom", "exam", "Phòng thi"),
       ("HanViet", "hanviet", "Hán Việt"), ("Profile", "user", "Cá nhân")]


def nav(active):
    out = '<nav class="nav" aria-label="Điều hướng chính">'
    for f, ic, label in NAV:
        cur = ' aria-current="page"' if f == active else ""
        out += f'<a href="{f}.dc.html"{cur}><span class="pill">{icon(ic)}</span>{label}</a>'
    return out + "</nav>"


def footer(html):
    """Pinned bar under <main class="main scroll">, above kit.nav if there is one: the screen's primary action."""
    return f'<div class="foot-bar">{html}</div>'


def dialog(title, text, actions):
    """Put inside .app, wrapped in an sc-if. actions: concatenated btn() strings."""
    return (f'<div class="scrim"><div class="dialog" role="alertdialog" aria-modal="true" aria-label="{title}">'
            f'<h2>{title}</h2><p>{text}</p>{actions}</div></div>')


def sc_if(hole, inner, hint=True):
    return f'<sc-if value="{{{{ {hole} }}}}" hint-placeholder-val="{{{{ {"true" if hint else "false"} }}}}">{inner}</sc-if>'


# ---------------- Japanese sentences ----------------
HV_GAP = 2  # px kept clear between the Hán Việt labels of neighbouring kanji


def hv_width(text, px, ls=0.0):
    """Width in px of an upper-case Hán Việt label in Be Vietnam Pro 700 at px, with letter-spacing ls (em)."""
    t = unicodedata.normalize("NFC", text.upper())
    return sum(_HVW.get(c, _HVAVG) for c in t) / 1000 * px + ls * px * len(t)


def hv_cols(chars, px=10, ls=0.0, gap=HV_GAP):
    """min-width (px) of each kanji column in a word: [(kanji, hanviet or None), ...].
    A label next to another label gets gap px of room so the two never touch ("HỌC SINH", not "HỌCSINH")."""
    lab = [bool(h) for _, h in chars]
    out = []
    for i, (_, h) in enumerate(chars):
        if not h:
            out.append(0)
            continue
        near = (i > 0 and lab[i - 1]) or (i + 1 < len(chars) and lab[i + 1])
        out.append(math.ceil(hv_width(h, px, ls) + (gap if near else 0)))
    return out


def hv_base(chars, px=10, ls=0.0):
    """The .ch columns of one word, Hán Việt under each kanji (hv mode of Ja.jp)."""
    return "".join(f'<span class="ch" style="min-width: {w}px"><span>{c}</span>'
                   + (f'<span class="h" lang="vi">{h}</span>' if h else "") + "</span>"
                   for (c, h), w in zip(chars, hv_cols(chars, px, ls)))


class Ja:
    """One per screen. Segments: plain str (kana, punctuation) or (reading, kanji) or
    (reading, [(kanji, hanviet), ...]). Only the kanji part is tappable.
    hv_size and hv_ls must match the screen's CSS for .jp.hv .h (font-size in px, letter-spacing in em).
    Put script(...) state: jp.state() and jp.vals() in renderVals, see README."""

    def __init__(self, hv_size=10, hv_ls=0.0):
        self.n = 0
        self.hv_size, self.hv_ls = hv_size, hv_ls

    def jp(self, segs, hv=False, size=22, cls="", style=""):
        out = f'<p class="jp {"hv " if hv else ""}{cls}" lang="ja" style="font-size: {size}px; {style}">'
        for s in segs:
            if isinstance(s, str):
                out += s
                continue
            reading, kanji = s
            chars = kanji if isinstance(kanji, list) else [(kanji, None)]
            k = self.n = self.n + 1
            word_ = "".join(c for c, _ in chars)
            if hv:  # one column per kanji, wide enough for its Hán Việt
                base = hv_base(chars, self.hv_size, self.hv_ls)
            else:
                base = word_
            out += (f'<button type="button" class="k" onClick="{{{{ t{k} }}}}" aria-pressed="{{{{ p{k} }}}}" '
                    f'aria-label="{word_}, chạm để hiện cách đọc"><span class="rt {{{{ f{k} }}}}">{reading}</span>'
                    f'<span class="base">{base}</span></button>')
        return out + "</p>"

    def js(self):
        """Statements that add the furigana holes to an object named out."""
        return (f"for (let k = 1; k <= {self.n}; k++) {{ const on = !!(this.state.open || {{}})[k]; out['f' + k] = on ? '' : 'off'; out['p' + k] = on; "
                "out['t' + k] = () => this.setState({ open: { ...(this.state.open || {}), [k]: !on } }); }")


# ---------------- page ----------------
def page(title, body, *, ground=YELLOW, height=844, css="", script="", props=None, cls=""):
    """A whole .dc.html. script: the body of class Component (state, renderVals, ...)."""
    p = {"$preview": {"width": 390, "height": height}}
    p.update(props or {})
    data = json.dumps(p, ensure_ascii=False).replace("&", "&amp;").replace("'", "&#39;")
    return f"""<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<title>{title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="{FONTS}">
<style>
{CSS}{css}
</style>
</helmet>
<div class="app {cls}" style="height: {height}px; background: {ground}">
{body}
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{data}'>
class Component extends DCLogic {{
{script}
}}
</script>
</body>
</html>
"""


def write(name, html):
    os.makedirs(PROJECT, exist_ok=True)
    with io.open(os.path.join(PROJECT, name + ".dc.html"), "w", encoding="utf-8", newline="\n") as f:
        f.write(html)


def edge(url, w, h, *args, key="p"):
    """Run headless Edge with a throwaway profile; retries because it sometimes hangs."""
    for attempt in range(3):
        prof = tempfile.mkdtemp(prefix="kv-")
        try:
            return subprocess.run([EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--no-first-run",
                                   "--disable-extensions", f"--user-data-dir={prof}", "--virtual-time-budget=5000",
                                   f"--window-size={w},{h}", *args, url], capture_output=True, timeout=45).stdout
        except subprocess.TimeoutExpired:
            if attempt == 2:
                raise
        finally:
            shutil.rmtree(prof, ignore_errors=True)


def shot(html_path, png, w, h):
    edge("file:///" + html_path.replace(os.sep, "/"), w, h, f"--screenshot={png}")


def shot_html(name, body, w, h):
    os.makedirs(PREVIEW, exist_ok=True)
    path = os.path.join(PREVIEW, name + ".html")
    io.open(path, "w", encoding="utf-8").write(
        f'<!doctype html><html lang="vi"><head><meta charset="utf-8"><link rel="stylesheet" href="{FONTS}"></head>{body}')
    shot(path, os.path.join(PREVIEW, name + ".png"), w, h)
