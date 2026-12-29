"""S15 Danh sách từ (UC03). Two parts, one grid of karuta cards each. Marking applies to the open part."""
import kit

STATES = {
    "": {},
    "learned": {"state": {"learned": True}},
    "vocab": {"state": {"tab": "voc"}},
    "end": {"state": {"__scrollEnd": True}},
    "vocab-end": {"state": {"tab": "voc", "__scrollEnd": True}},
}

# (chars, meaning, wide)
KANJI = [
    ([("私", "TƯ")], "tôi, riêng"), ([("先", "TIÊN")], "trước"), ([("生", "SINH")], "sống, sinh ra"), ([("学", "HỌC")], "học"),
    ([("大", "ĐẠI")], "to, lớn"), ([("人", "NHÂN")], "người"), ([("日", "NHẬT")], "mặt trời, ngày"), ([("本", "BẢN")], "sách, gốc"),
]
VOCAB = [
    ([("私", "TƯ")], "tôi", False),
    ([("先", "TIÊN"), ("生", "SINH")], "giáo viên", False),
    ([("学", "HỌC"), ("生", "SINH")], "sinh viên, học sinh", False),
    ([("大", "ĐẠI"), ("学", "HỌC"), ("生", "SINH")], "sinh viên đại học", False),
    ([("日", "NHẬT"), ("本", "BẢN"), ("人", "NHÂN")], "người Nhật", True),
    ([("ベトナム", None), ("人", "NHÂN")], "người Việt Nam", True),
    ([("はじめまして", None)], "rất vui được gặp bạn", True),
    ([("どうぞよろしく", None)], "rất mong được giúp đỡ", True),
]

CSS = """
.wl .main{position:relative;gap:14px;padding:10px 20px 20px}
.wl .topbar{position:relative}
.wl .foot-bar{background:transparent}
.wash{position:absolute;inset:0;background:var(--tint)}
.wl h1+p{font-size:13px}
.wl .seg button{display:flex;align-items:center;justify-content:center;gap:8px}
.wl .seg button .ja{width:30px;height:30px;border-radius:15px;display:grid;place-items:center;color:#fff;font-size:17px;padding-bottom:2px;background:var(--edge)}
.wl .seg button[aria-pressed=true]{background:var(--tx);color:#fff}
.wl .seg button[aria-pressed=true] .ja{background:#fff;color:var(--tx)}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.tile.card{align-items:stretch;justify-content:flex-start;padding:0;--k:28px;overflow:hidden}
.tile .kana{top:6px;right:6px;pointer-events:none}
.tile .open{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;min-height:66px;padding:10px 4px 6px}
.tile .word{font-size:30px}
.tile.long .open{padding-right:26px}
.kanjigrid .tile .word{font-size:52px}
.tile .foot{display:flex;align-items:center;gap:8px;padding:0 4px 4px 10px;min-height:52px}
.tile .mean{flex:1;min-width:0;font:700 13px/1.3 'Be Vietnam Pro',sans-serif;align-self:stretch;display:flex;align-items:center;text-wrap:balance}
.tile .icbtn{background:var(--tint);color:var(--tx);box-shadow:none}
.tile .icbtn:active{transform:scale(.9)}
.tile.wide{grid-column:1/-1;flex-direction:row;align-items:center}
.tile.wide .open{align-items:flex-start;gap:6px;min-height:80px;padding:10px 8px 10px 14px}
/* wide rows: Japanese, Hán Việt and meaning share one left edge */
.tile.wide .word{justify-content:flex-start;gap:8px}
.tile.wide .word>span{align-items:flex-start;padding:0;min-width:0!important}
.tile.wide .word i{padding:0}
.tile.wide .word{font-size:26px}
.tile.wide .open .mean{flex:none;align-self:flex-start}
.tile.wide .icbtn{margin-right:44px}
.hop{animation:hop .45s cubic-bezier(.16,1,.3,1) both}
.grid .hop:nth-child(2){animation-delay:.04s}.grid .hop:nth-child(3){animation-delay:.08s}.grid .hop:nth-child(4){animation-delay:.12s}
.grid .hop:nth-child(5){animation-delay:.16s}.grid .hop:nth-child(6){animation-delay:.2s}.grid .hop:nth-child(7){animation-delay:.24s}.grid .hop:nth-child(8){animation-delay:.28s}
@keyframes hop{0%{transform:none}45%{transform:translateY(-9px) rotate(-3deg)}100%{transform:none}}
.note{text-align:center;font-size:13px;line-height:1.4}
.donebox{display:flex;align-items:center;gap:14px;background:#12663F;color:#fff;border-radius:18px;padding:6px 14px}
.donebox h2{display:flex;align-items:center;gap:8px}
.donebox p{font-size:13px;line-height:1.45}
"""

SCRIPT = r"""
state = { tab: 'kan', learned: false };
renderVals() {
  const s = this.state;
  const toTop = () => { const m = document.querySelector('.wl .main'); if (m) m.scrollTop = 0; };
  const isKan = s.tab === 'kan', isVoc = !isKan;
  const kanDone = s.learned, open = isKan && !kanDone;
  const done = kanDone ? 3 : 2;
  const pips = [];
  for (let i = 0; i < 8; i++) pips.push({ c: i < done ? 'on' : '' });
  return {
    isKan, isVoc, kanDone, open, closed: !open, pips, count: done + '/8',
    skcls: isKan ? 'sk-kanji' : 'sk-vocab',
    kanOn: String(isKan), vocOn: String(isVoc),
    justKan: isKan && kanDone,
    hop: isKan && kanDone ? 'hop' : '',
    pickKan: () => this.setState({ tab: 'kan' }, toTop),
    pickVoc: () => this.setState({ tab: 'voc' }, toTop),
    mark: () => this.setState({ learned: true })
  };
}
"""


def _tile(skill, chars, meaning, wide=False, extra=""):
    text = "".join(c for c, _ in chars)
    hv = " ".join(h for _, h in chars if h)
    label = f"{text}, {hv + ', ' if hv else ''}{meaning}. Xem chi tiết"
    mean = f'<span class="mean">{meaning}</span>'
    sound = kit.icbtn("sound", "Nghe " + text)
    if wide:
        inner = f'<a class="open" href="Detail.dc.html" aria-label="{label}">{kit.word(chars)}{mean}</a>{sound}'
    else:
        inner = (f'<a class="open" href="Detail.dc.html" aria-label="{label}">{kit.word(chars)}</a>'
                 f'<span class="foot">{mean}{sound}</span>')
    return f'<div class="card small sk-{skill} tile {"wide" if wide else "long" if len(chars) > 2 else ""} {extra}">{kit.kana(skill)}{inner}</div>'


def _tab(skill, on, pick, done):
    name, ch = kit.SKILLS[skill][:2]
    mark = kit.sc_if(done, kit.icon("check", 18, 3.2), False) if done != "true" else kit.icon("check", 18, 3.2)
    sr = f'<span class="ja" lang="ja" aria-hidden="true">{ch}</span><span>{name}</span>{mark}'
    return (f'<button type="button" class="sk-{skill}" aria-pressed="{{{{ {on} }}}}" onClick="{{{{ {pick} }}}}">{sr}</button>')


def build():
    seg = ('<div class="seg" role="group" aria-label="Chọn phần">' + _tab("vocab", "vocOn", "pickVoc", "true") +
           _tab("kanji", "kanOn", "pickKan", "kanDone") + "</div>")
    kanji = '<div class="grid kanjigrid">' + "".join(_tile("kanji", c, m, extra="{{ hop }}") for c, m in KANJI) + "</div>"
    vocab = '<div class="grid">' + "".join(_tile("vocab", c, m, w) for c, m, w in VOCAB) + "</div>"
    mark = '<p class="note">Các thẻ này vào lịch ôn từ ngày mai.</p>' + kit.btn("Đánh dấu đã học", on="mark")
    done = lambda name: ('<div class="donebox land" role="status">' + kit.cat("happy", 56, label="") +
                         f'<div><h2>{kit.icon("check", 22, 3.2)}{name} đã học</h2><p>Các thẻ này vào lịch ôn từ ngày mai.</p></div></div>' +
                         kit.btn("Về bài học", "secondary", href="Lesson1.dc.html"))
    body = ('<div class="wash {{ skcls }}" aria-hidden="true"></div>' +
            kit.topbar(kit.pips_live(), "{{ count }}", close="Lesson1.dc.html") +
            '<main class="main scroll"><div><h1>Danh sách từ</h1><p>Bài 1: Giới thiệu bản thân</p></div>' + seg +
            kit.sc_if("isKan", kanji) + kit.sc_if("isVoc", vocab, False) +
            "</main>" +
            kit.footer(kit.sc_if("open", mark) + kit.sc_if("justKan", done("Kanji"), False) +
                       kit.sc_if("isVoc", done("Từ vựng"), False)))
    return kit.page("S15 Danh sách từ", body, ground=kit.SKILLS["kanji"][3], height=844, css=CSS, script=SCRIPT, cls="wl")
