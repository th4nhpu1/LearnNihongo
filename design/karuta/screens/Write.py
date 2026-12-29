"""S07 山 (UC05). The writing cell is the hero. Prototype: tapping the cell stands for drawing
the expected stroke correctly. Initial state: stroke 1 accepted, stroke 2 missed twice."""
import kit

STATES = {
    "": {},
    "memory": {"state": {"mode": "memo"}},
    "stroke3": {"state": {"done": 2, "miss": False, "hint": True, "hints": 1}},
    "restart": {"state": {"done": 0, "miss": False, "mistakes": 0}},
    "order": {"state": {"replay": 2}},
    "finished": {"state": {"done": 3, "miss": False}},
}

STROKES = ["M50 17V74", "M23 41V74.5Q23 76 25 76H76", "M78 39V81"]
STARTS = [(50, 10), (23, 34), (78, 32)]
# guide arrow head at the end of each stroke: (path)
HEADS = ["M46 72L50 79L54 72Z", "M74 72L81 76L74 80Z", "M74 78L78 85L82 78Z"]

CSS = """
.write .main{gap:24px;padding:8px 20px 12px}
.write .main:has(.stats){gap:14px}
.write .topbar .pips i{width:34px}
.info{display:flex;align-items:center;gap:14px}
.info .col{flex:1;min-width:0;display:flex;flex-direction:column}
.info h1{display:flex;align-items:baseline;gap:10px}
.info h1 b{font-size:36px;line-height:1.15;color:#06666B}
.info p{font-size:14px}
.info p .ja{font-size:17px}
.cell{position:relative;width:350px;height:350px;flex:none;background:#fff;border:12px solid #0B8C93;border-radius:26px;box-shadow:0 14px 26px -12px rgba(35,48,77,.55)}
.cell.done{width:264px;height:264px;align-self:center}
.cell svg.ink{display:block;width:100%;height:100%}
.cell .kana{--k:44px;pointer-events:none}
.cell .tap{position:absolute;inset:0;z-index:2;border:0;background:transparent;border-radius:14px;cursor:crosshair}
.cell .replay{position:absolute;inset:0}
.cell .replay svg{background:#fff;border-radius:14px}
.off{display:none}
.draw{stroke-dasharray:1 2;stroke-dashoffset:0;animation:draw .6s ease-in-out both}
.draw.d1{animation-delay:.2s}.draw.d2{animation-delay:1s;animation-duration:.95s}.draw.d3{animation-delay:2.15s}
.num1,.num2,.num3{animation:pop .2s ease-out both}.num1{animation-delay:.1s}.num2{animation-delay:.9s}.num3{animation-delay:2.05s}
@keyframes draw{from{stroke-dashoffset:1.01}to{stroke-dashoffset:0}}
@keyframes pop{from{opacity:0}to{opacity:1}}
.pop{animation:draw .35s cubic-bezier(.16,1,.3,1) both;stroke-dasharray:1 2}
.chips{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}
.fb{display:flex;flex-direction:column;gap:12px}
.chip{display:flex;align-items:center;justify-content:center;gap:6px;min-height:36px;border-radius:12px;border:2px solid #6B7690;font:700 13px 'Be Vietnam Pro',sans-serif;background:#fff}
.chip.ok{background:#06666B;border-color:#06666B;color:#fff}
.chip.bad{background:#FDE7E3;border-color:#AE2D19;color:#AE2D19}
.msg{display:flex;align-items:flex-start;gap:10px;min-height:44px;font-size:14px;font-weight:600}
.msg.bad{color:#AE2D19}
.tools{display:grid;grid-template-columns:4fr 6fr 5fr;gap:8px}
.tools .btn{padding:4px;font-size:15px;border-width:2px;min-height:56px;line-height:1.15}
.stats{display:flex;align-items:center;gap:12px}
.stats .card{flex:1;min-height:92px;--w:5px;--r:14px;padding:6px 4px}
.stats .num{font-size:32px;line-height:1.15}
.stats .card span{font-size:13px}
.two{display:grid;grid-template-columns:1fr 1fr;gap:8px}
.two .btn{font-size:15px;padding:4px 6px;border-width:2px;line-height:1.15}
"""

SCRIPT = r"""
state = { mode: 'trace', done: 1, miss: true, hint: false, mistakes: 2, hints: 0, replay: 0 };
play() {
  const run = (this.state.replay || 0) + 1;
  this.setState({ replay: run });
  clearTimeout(this.timer);
  this.timer = setTimeout(() => this.setState({ replay: 0 }), 3600);
}
stroke() {
  const s = this.state;
  if (s.done >= 3) return;
  clearTimeout(this.timer);
  const done = s.done + 1;
  this.setState({ done, miss: false, hint: false, replay: 0, fresh: done });
  if (done === 3) this.play();
}
renderVals() {
  const s = this.state;
  const finished = s.done >= 3;
  const cur = finished ? -1 : s.done;
  const guide = !finished && (s.miss || s.hint);
  const demo = !finished && s.replay > 0;
  const out = {
    finished, writing: !finished, cellCls: finished ? 'done' : '',
    trace: s.mode === 'trace', tpl: s.mode === 'trace' && !finished ? '' : 'off',
    traceOn: String(s.mode === 'trace'), memoOn: String(s.mode === 'memo'),
    miss: s.miss ? '' : 'off', missed: s.miss && !demo,
    demo, attempt: !finished && !demo,
    doneTitle: s.replay > 0 ? 'Thứ tự nét chữ' : 'Viết xong chữ',
    count: finished ? 'Xong' : 'Nét ' + (s.done + 1) + '/3',
    pips: [0, 1, 2].map(i => ({ c: i < s.done ? 'on' : '' })),
    mistakes: s.mistakes, hints: s.hints,
    noHint: guide || demo,
    playA: s.replay > 0 && s.replay % 2 === 1, playB: s.replay > 0 && s.replay % 2 === 0,
    idle: !s.replay,
    stroke: () => this.stroke(),
    cellLabel: 'Ô viết. Viết nét ' + (s.done + 1),
    pickTrace: () => this.setState({ mode: 'trace' }),
    pickMemo: () => this.setState({ mode: 'memo' }),
    showHint: () => this.setState({ hint: true, hints: s.hints + 1 }),
    order: () => this.play(),
    restart: () => { clearTimeout(this.timer); this.setState({ done: 0, miss: false, hint: false, mistakes: 0, hints: 0, replay: 0, fresh: 0 }); },
    plain: !s.miss && !finished && !demo,
    say: s.done === 0 ? 'Viết nét 1: nét sổ ở giữa.' : s.done === 1 ? 'Viết nét 2.' : 'Nét 2 đúng. Viết nét 3.'
  };
  for (let i = 0; i < 3; i++) {
    const n = i + 1;
    // while the stroke order plays the chips say nothing about the attempt
    const ok = !demo && i < s.done, bad = !demo && i === cur && s.miss;
    out['s' + n] = i < s.done ? (s.fresh === n ? 'pop' : '') : 'off';
    out['g' + n] = guide && i === cur ? '' : 'off';
    out['ok' + n] = ok; out['bad' + n] = bad; out['wait' + n] = !ok && !bad;
    out['chip' + n] = ok ? 'ok' : bad ? 'bad' : '';
  }
  return out;
}
"""

_GRID = ('<path d="M50 3V97M3 50H97" stroke="#9FCDD1" stroke-width="0.6" stroke-dasharray="2.5 2.5" fill="none"/>')
_LINE = 'fill="none" stroke-linecap="round" stroke-linejoin="round"'


def _num(i, cls="", extra=""):
    x, y = STARTS[i]
    return (f'<g class="{cls}" {extra}><circle cx="{x}" cy="{y}" r="4.6" fill="#06666B"/>'
            f'<text x="{x}" y="{y + 2.3}" text-anchor="middle" font-size="6.5" font-weight="800" fill="#fff" font-family="Baloo 2, sans-serif">{i + 1}</text></g>')


def _cell_svg():
    tpl = f'<g class="{{{{ tpl }}}}" stroke="#D3E9EB" stroke-width="7" {_LINE}>' + "".join(f'<path d="{d}"/>' for d in STROKES) + "</g>"
    ink = "".join(f'<g class="{{{{ s{i + 1} }}}}"><path d="{d}" pathLength="1" stroke="#23304D" stroke-width="6" {_LINE}/></g>'
                  for i, d in enumerate(STROKES))
    # the learner's wrong second stroke: it curves off instead of turning at the corner
    wrong = f'<path class="{{{{ miss }}}}" d="M25 42C26 53 27 62 31 68C40 66 53 59 65 51" stroke="#E8452F" stroke-width="4.5" {_LINE}/>'
    guides = "".join(f'<g class="{{{{ g{i + 1} }}}}"><path d="{d}" stroke="#06666B" stroke-width="1.8" stroke-dasharray="3 3" {_LINE}/>'
                     f'<path d="{HEADS[i]}" fill="#06666B"/>{_num(i)}</g>' for i, d in enumerate(STROKES))
    return f'<svg class="ink" viewBox="0 0 100 100" aria-hidden="true">{_GRID}{tpl}{ink}{wrong}{guides}</svg>'


def _anim_svg():
    body = "".join(f'<path class="draw d{i + 1}" d="{d}" pathLength="1" stroke="#23304D" stroke-width="6" {_LINE}/>' for i, d in enumerate(STROKES))
    nums = "".join(_num(i, f"num{i + 1}") for i in range(3))
    return f'<svg class="ink" viewBox="0 0 100 100" role="img" aria-label="Thứ tự nét chữ 山: sổ giữa; sổ trái rồi ngang đáy, liền một nét; sổ phải">{_GRID}{body}{nums}</svg>'


def _replay(hole, key):
    return kit.sc_if(hole, f'<div class="replay" data-k="{key}">{_anim_svg()}</div>', False)


def build():
    cell = ('<div class="cell sk-writing {{ cellCls }}">' + _cell_svg() +
            kit.sc_if("writing", '<button type="button" class="tap" onClick="{{ stroke }}" aria-label="{{ cellLabel }}"></button>') +
            _replay("playA", "a") + _replay("playB", "b") + kit.kana("writing") + "</div>")
    info = ('<div class="info"><div class="col"><h1><b>SƠN</b><span>núi</span></h1>'
            '<p>Viết, 3 nét. Âm đọc <span class="ja" lang="ja">さん / やま</span></p></div>' +
            kit.sc_if("writing", kit.cat("brush", 84, label="")) + "</div>")
    seg = kit.segmented([("Tô theo mẫu", "{{ traceOn }}", "pickTrace"), ("Viết từ trí nhớ", "{{ memoOn }}", "pickMemo")], "Chế độ viết")

    def chip(n):
        return (f'<span class="chip {{{{ chip{n} }}}}">' + kit.sc_if(f"ok{n}", kit.icon("check", 16, 3.2), n == 1) +
                kit.sc_if(f"bad{n}", kit.icon("cross", 16, 3.2), n == 2) + f"Nét {n}" +
                kit.sc_if(f"ok{n}", " đúng", n == 1) + kit.sc_if(f"bad{n}", " sai", n == 2) + "</span>")

    msg = (kit.sc_if("missed", '<p class="msg bad" role="status">' + kit.icon("warn", 22) +
                     "<span>Nét 2 chưa đúng. Kéo thẳng xuống rồi rẽ phải, liền một nét.</span></p>") +
           kit.sc_if("plain", '<p class="msg" role="status">' + kit.icon("pen", 22) + "<span>{{ say }}</span></p>", False) +
           kit.sc_if("demo", '<p class="msg" role="status">' + kit.icon("replay", 22) +
                     "<span>Đang xem thứ tự nét: sổ giữa; sổ trái rồi ngang đáy liền một nét; sổ phải.</span></p>", False))
    tools = ('<div class="tools">' + kit.btn("Gợi ý", "secondary", on="showHint", disabled="noHint") +
             kit.btn("Xem thứ tự nét", "secondary", on="order") + kit.btn("Viết lại chữ", "secondary", on="restart") + "</div>")
    stat = lambda hole, label, skill: f'<div class="card small sk-{skill} land"><b class="num">{{{{ {hole} }}}}</b><span>{label}</span></div>'
    fin = ('<h2 class="center" role="status">{{ doneTitle }} <span class="ja" lang="ja">山</span></h2>'
           '<div class="stats">' + kit.cat("happy", 92, label="") + stat("mistakes", "Lần sai", "kanji") +
           stat("hints", "Gợi ý đã dùng", "writing") + "</div>"
           '<div class="two">' + kit.btn("Xem thứ tự nét", "secondary", on="order") +
           kit.btn("Viết lại chữ", "secondary", on="restart") + "</div>")
    foot = (kit.sc_if("writing", tools) +
            kit.sc_if("finished", kit.btn("Chữ tiếp theo", href="Write.dc.html") +
                      kit.btn("Về bài học", "quiet", href="Lesson1.dc.html"), False))
    chips = '<div class="chips">' + chip(1) + chip(2) + chip(3) + "</div>"
    body = (kit.topbar('<span class="pips sk-writing" aria-hidden="true"><sc-for list="{{ pips }}" as="p" hint-placeholder-count="3">'
                       '<i class="{{ p.c }}"></i></sc-for></span>', "{{ count }}", close="Lesson1.dc.html") +
            '<main class="main scroll">' + info + kit.sc_if("writing", seg) + cell +
            kit.sc_if("writing", '<div class="fb">' + chips + msg + "</div>") + kit.sc_if("finished", fin, False) +
            "</main>" + kit.footer(foot))
    return kit.page("S07 山", body, ground=kit.SKILLS["writing"][3], height=844, css=CSS, script=SCRIPT, cls="write")
