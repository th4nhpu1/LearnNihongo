# Karuta kit

## Add a screen
1. Create `screens/<Name>.py`. Name is one of the 18 file names (Path, Grammar, Detail, ...). One file per screen; do not edit `kit/`, `preview.js`, `build.py` or another screen.
2. Run from the `karuta` folder:
       python build.py <Name>
   It writes `project/<Name>.dc.html`, renders every state to `preview/<Name>[-state].png` (+ `preview/sheet-<Name>.png`) and prints problems (tags, holes, links, overflow, clipping, 48px targets, contrast, text under a kana circle). Look at the PNGs.
3. After everyone is done, one person runs `python build.py --canvas` and `python build.py`.

Other modes:
- `python build.py --static [Name ...]` writes `project/` and runs only the checks that need no browser (tags, holes, links, emoji). Works on any machine.
- `python build.py --fit [Name ...]` renders every state, then rewrites `height=` in `screens/<Name>.py` to the smallest height (at least 844px) that holds the tallest state. Run `python build.py` again afterwards for fresh pictures, then `--canvas`. Main and Review use the default height and are left alone.
- Renders run `KARUTA_JOBS` browsers at a time (default 4). The browser is Edge, or Chrome/Chromium if Edge is missing; set `KARUTA_BROWSER` to a path to choose one.
- Besides the checks above, a render reports `HV TOUCH` when two Hán Việt labels on one line touch, and prints `fits in Npx` when the board is taller or shorter than its tallest state needs.

Clickable prototype: open `preview/<Name>.html` in a browser (links between built screens work).

```python
import kit
STATES = {"": {}, "wrong": {"state": {"picked": 1, "checked": True}}, "no-voice": {"props": {"coGiong": False}}}
CSS = ".x{...}"                      # screen-only CSS
def build():
    body = kit.topbar(kit.pips(2, 8), "2/8", close="Lesson1.dc.html") + '<main class="main">...</main>'
    return kit.page("S09 Bài tập", body, ground=kit.SKILLS["exercise"][3], height=844, css=CSS,
                    script="state = {picked: -1}; renderVals() { return {}; }")
```

`.app` is a 390px flex column of fixed height: top bar, `<main class="main">` (flex 1), then `kit.nav(...)` on tab screens. Raise `height` if the check says CLIPPED, or keep 844 and give `.main` the class `scroll` (with `overflow-y:auto` and `.main>*{flex:none}`; see screens/Lesson1.py). `class="push"` pins an element to the bottom.

## Rules (from the direction contract)
- Grounds: tab screens `kit.GROUND[today|path|exam|hanviet|me]` (exam is dark: add class `dark`, and keep text inside white cards ink-coloured). Focused practice: `kit.SKILLS[key][3]`.
- One `.btn.primary` per screen state. No label above a heading, no emoji or glyph icons, no gradients, no coloured side borders.
- Hán Việt under each kanji on cards. Furigana hidden until tapped. S17: no cat, no tilt, no motion, no furigana/Hán Việt.
- A skill colour always comes with its kana and name. A state is never colour alone.
- UI text: Vietnamese, concise, neutral.
- Template format: `{{ name }}` is a lookup only; `onClick="{{ fn }}"`; `<sc-if>`/`<sc-for>` with hint attributes (`kit.sc_if`).

## Tokens
`INK, INK_2, CTA, DEEP, YELLOW, GROUND, SKILLS[key] = (name, kana, edge, tint, text), TYPE, RADIUS, SPACE, EDGE_W, EASE`.
Skill keys: vocab grammar kanji exercise reading listening speaking writing. CSS class `sk-<key>` sets `--edge`, `--tint`, `--tx`.

## Helpers, one example each
| Helper | Example |
|---|---|
| card | `kit.card("hero", "vocab", chars=[("学","HỌC"),("生","SINH")], fold="Chạm để lật", on="flip")` (sizes hero, medium, small; `inner=`, `href=`) |
| word | `kit.word([("先","TIÊN"),("生","SINH")])` |
| kana | `kit.kana("reading")` |
| row | `kit.row("Đọc", "Đoạn tự giới thiệu", skill="reading", href="Reading.dc.html")`; without `skill` a plain white row (`right=` for a trailing item) |
| btn | `kit.btn("Kiểm tra", on="check", disabled="noPick")`, `kit.btn("Bỏ qua", "quiet", on="skip")`, `kit.btn("Về lộ trình", "secondary", href="Path.dc.html")` |
| icbtn | `kit.icbtn("sound", "Nghe", on="play")` |
| icon | `kit.icon("mic", 28)`; names in `kit.ICONS` |
| choice | `kit.choice("giáo viên", state="{{ s0 }}", on="pick0")`; renderVals returns s0 = idle, selected, correct or wrong |
| segmented | `kit.segmented([("N5","{{ is5 }}","to5"),("N4","{{ is4 }}","to4")], "Cấp độ")` |
| switch | `kit.switch("Luôn hiện furigana", "furi", "toggleFuri")` |
| pips | `kit.pips(2, 8, label="Đã xong 2 trên 8 phần")`; live: `kit.pips_live("pips")` with `pips: [{c:'on'}, {c:''}, ...]` |
| topbar | `kit.topbar(kit.pips_live(), "{{ count }}", close="Main.dc.html")` |
| nav | `kit.nav("Path")` |
| dialog | `kit.sc_if("leaving", kit.dialog("Thoát bài thi?", "Bài làm sẽ không được lưu.", kit.btn("Ở lại", on="stay") + kit.btn("Thoát", "quiet", href="ExamRoom.dc.html")), False)` |
| cat | `kit.cat("headphones", 140)`; poses reach peek sleep happy headphones brush read headband; `kit.cat_group(pose, transform)` inside your own `<svg>` |
| Ja.jp | below |

```python
ja = kit.Ja()          # one per screen
html = ja.jp([("わたし", "私"), "は", ("がくせい", [("学","HỌC"),("生","SINH")]), "です。"])   # hv=True shows Hán Việt under
# kit.Ja(hv_size=12, hv_ls=.01) when the screen's CSS makes .jp.hv .h 12px with .01em letter-spacing: column widths are measured from Be Vietnam Pro so labels never touch
script = "state = { open: {} };\nrenderVals() { const out = {};\n" + ja.js() + "\nreturn out; }"
```
Call `ja.jp` for every sentence before `ja.js()`. To force all furigana on, set `state.open = {1:true, ...}`.

`peek` cat: the card edge it looks over is at y=118 of its 142-unit-high box; position it with
`margin-bottom: -(width/152*24)px` so the paws hang over the card.

## Motion classes
`.flip > .flip-in > .face.front + .face.back` (toggle `.on`), `.land`, `.deal`, `.tilt`, `.fly-left|right|up|down`. All are off under reduced motion. Exam screens use none.
