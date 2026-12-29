"""S09 Bài tập (UC08). Particle fill-in: pick a card, Kiểm tra, the card lands in the blank, Tiếp tục."""
import kit

OPTIONS = ["は", "の", "も", "を"]
STATES = {
    "": {},
    "selected": {"state": {"picked": 0}},
    "correct": {"state": {"picked": 0, "checked": True}},
    "wrong": {"state": {"picked": 2, "checked": True}},
    "furigana": {"state": {"open": {"1": True, "2": True}}},
}

CSS = """
/* Han Viet gets its own line under the glyphs */
.jp.hv{line-height:64px}
.jp.hv .k{height:62px}
.jp.hv .h{top:44px;font-size:12px;line-height:16px;letter-spacing:.01em}
.jp.hv .ch{margin:0 5px}
.jp.hv .k .ch>span:first-child{text-underline-offset:4px}
.exer .main{gap:14px;padding:10px 20px 12px}
.head h1{font-size:28px}
.q.card{height:264px;padding:14px 8px;--k:44px;gap:4px;align-items:center}
.q .target{font:800 28px/1.3 'Baloo 2',sans-serif;padding:20px 8px 0}
.q .jp{margin:8px 0 0;white-space:nowrap}
.q .jp .k .rt{top:-8px}
.blank{display:inline-block;width:58px;height:66px;margin:0 4px;vertical-align:middle;border:3px dashed #4B4FC4;border-radius:12px;background:#E8E9FA;position:relative;top:-6px}
.blank:has(.put.correct){border-color:transparent;background:transparent}
.put{position:absolute;inset:-3px;display:grid;place-items:center;border-radius:12px;background:#fff;border:4px solid #23304D;font:600 30px/1 'Klee One',serif;box-shadow:0 6px 12px -6px rgba(35,48,77,.6);padding-bottom:4px;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.put.correct{border-color:#12663F;background:#DDF4E8;transform:rotate(-6deg);animation:slam .55s cubic-bezier(.16,1,.3,1) both}
.put.wrong{border-color:#AE2D19;background:#FDE7E3;animation:none}
@keyframes slam{0%{transform:translateY(90px) scale(1.25) rotate(12deg)}60%{transform:translateY(-10px) scale(1.08) rotate(-9deg)}100%{transform:rotate(-6deg)}}
.hand{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:8px;padding:0 3px}
.opt{display:flex;flex-direction:column;align-items:center;justify-content:flex-start;gap:4px;height:172px;padding:18px 2px 8px;background:#fff;border:5px solid #4B4FC4;border-radius:14px;color:#23304D;cursor:pointer;box-shadow:0 8px 14px -8px rgba(35,48,77,.55);transition:transform .25s cubic-bezier(.16,1,.3,1)}
.opt:nth-child(odd){transform:rotate(-1.8deg)}.opt:nth-child(even){transform:rotate(1.8deg)}
.opt b{font:600 54px/1.35 'Klee One',serif}
.opt span{display:flex;flex-direction:column;align-items:center;gap:2px;font:700 12px/1.25 'Be Vietnam Pro',sans-serif;text-align:center}
.opt.selected{background:#E8E9FA;border-color:#23304D;transform:none}
.opt.correct{background:#DDF4E8;border-color:#12663F;color:#12663F;transform:none}
.opt.wrong{background:#FDE7E3;border-color:#AE2D19;color:#AE2D19}
.opt:disabled{cursor:default}
.opt.spent{border-color:#C3CADB;box-shadow:none}
/* reserved room under the choices: checking never moves the card or the choices */
.slot{display:flex;flex-direction:column;align-items:center;gap:4px;min-height:140px}
.slot>.hint{font-size:13px;text-align:center}
.slot .btn.quiet{color:#3A3DA3}
.result{align-self:stretch;display:flex;flex-direction:column;gap:4px;border-radius:22px;padding:8px 16px 12px;animation:deal .3s cubic-bezier(.16,1,.3,1) both}
.result .hd{display:flex;align-items:center;gap:8px;min-height:48px}
.result .hd h2{flex:1;display:flex;align-items:center;gap:8px;font-size:22px}
.result .hd .btn.quiet{padding:0 0 0 4px;font-size:15px}
.result.ok h2{color:#12663F}.result.no h2{color:#AE2D19}
.result.ok{background:#DDF4E8}.result.no{background:#FDE7E3}
.result p{font-size:14px;line-height:1.5}
.result .ja{font-size:16px}
"""

SCRIPT_HEAD = r"""
state = { picked: -1, checked: false, open: {} };
renderVals() {
  const s = this.state;
  const OPTS = ['は', 'の', 'も', 'を'];
  const picked = s.picked, checked = !!s.checked;
  const right = checked && picked === 0, wrong = checked && picked !== 0;
  const out = {
    checked, unchecked: !checked, right, wrong,
    noPick: picked < 0,
    filled: picked >= 0, put: picked >= 0 ? OPTS[picked] : '',
    putCls: right ? 'correct' : wrong ? 'wrong' : '',
    blankLabel: picked >= 0 ? 'Chỗ trống: ' + OPTS[picked] : 'Chỗ trống',
    check: () => { if (this.state.picked >= 0) this.setState({ checked: true }); }
  };
  OPTS.forEach((o, i) => {
    const mine = picked === i, answer = i === 0;
    out['c' + i] = !checked ? (mine ? 'selected' : '') : answer ? 'correct' : mine ? 'wrong' : 'spent';
    out['on' + i] = String(mine);
    out['sel' + i] = !checked && mine;
    out['yes' + i] = checked && answer;
    out['no' + i] = wrong && mine;
    out['mine' + i] = checked && mine;
    out['key' + i] = wrong && answer;
    out['p' + i + 'pick'] = () => this.setState({ picked: i });
  });
"""


def _opt(i, ch):
    label = (kit.sc_if(f"sel{i}", "Đã chọn", False) +
             kit.sc_if(f"yes{i}", kit.icon("check", 20, 3.4), False) + kit.sc_if(f"no{i}", kit.icon("cross", 20, 3.4), False) +
             kit.sc_if(f"mine{i}", "Bạn chọn", False) + kit.sc_if(f"key{i}", "Đáp án đúng", False))
    return (f'<button type="button" class="opt {{{{ c{i} }}}}" onClick="{{{{ p{i}pick }}}}" aria-pressed="{{{{ on{i} }}}}" '
            f'disabled="{{{{ checked }}}}"><b lang="ja">{ch}</b><span>{label}</span></button>')


def build():
    ja = kit.Ja(hv_size=12, hv_ls=.01)  # matches .jp.hv .h in CSS
    blank = ('<span class="blank" role="img" aria-label="{{ blankLabel }}">' +
             kit.sc_if("filled", '<span class="put {{ putCls }}">{{ put }}</span>', False) + "</span>")
    line = ja.jp([("わたし", [("私", "TƯ")]), blank, ("がくせい", [("学", "HỌC"), ("生", "SINH")]), "です。"], hv=True, size=30)
    q = ('<div class="card hero sk-exercise q">' + kit.kana("exercise") + '<p class="target">Tôi là sinh viên.</p>' + line + "</div>")
    hand = ('<div class="hand" role="group" aria-label="Chọn trợ từ">' + "".join(_opt(i, c) for i, c in enumerate(OPTIONS)) + "</div>")
    why = ('<p><span class="ja" lang="ja">は</span> (đọc “wa”) đánh dấu <span class="ja" lang="ja">私</span> là chủ đề. '
           'Dùng <span class="ja" lang="ja">も</span> thì nghĩa thành “Tôi cũng là sinh viên”.</p>')
    grammar = kit.btn("Xem ngữ pháp", "quiet", href="Grammar.dc.html")
    result = lambda cls, icon, title, extra: (f'<div class="result {cls}" role="status"><div class="hd"><h2>{kit.icon(icon, 24, 3.4)}{title}</h2>'
                                              f'{extra}{grammar}</div>{why}</div>')
    slot = ('<div class="slot">' +
            kit.sc_if("unchecked", '<p class="hint muted">Chạm vào chữ Hán để hiện cách đọc.</p>' + grammar) +
            kit.sc_if("right", result("ok", "check", "Đúng", kit.cat("happy", 44, label="")), False) +
            kit.sc_if("wrong", result("no", "cross", "Chưa đúng", ""), False) + "</div>")
    foot = (kit.sc_if("unchecked", kit.btn("Kiểm tra", on="check", disabled="noPick")) +
            kit.sc_if("checked", kit.btn("Tiếp tục", href="Lesson1.dc.html"), False))
    body = (kit.topbar(kit.pips(3, 8, ["exercise"] * 8, "Câu 3 trên 8"), "3/8", close="Lesson1.dc.html") +
            '<main class="main scroll"><div class="head"><h1>Điền trợ từ</h1><p class="small">Bài tập ngữ pháp</p></div>' + q + hand +
            slot + "</main>" + kit.footer(foot))
    script = SCRIPT_HEAD + ja.js() + "\n  return out;\n}"
    return kit.page("S09 Bài tập", body, ground=kit.SKILLS["exercise"][3], height=844, css=CSS, script=script, cls="exer")
