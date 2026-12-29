"""S11 Hán Việt (UC10). Each sound pattern pairs a Vietnamese ending with the kana it tends to give.
The same yellow boxed marker sits on the ending and on the resulting kana. Guessing mode turns the
readings face down."""
import kit

STATES = {
    "": {},
    "c": {"state": {"shown": 2}},
    "t": {"state": {"shown": 3}},
    "ng": {"state": {"shown": 4}},
    "closed": {"state": {"shown": 0}},
    "guess": {"state": {"shown": 2, "quiz": True}},
    "guess-flipped": {"state": {"shown": 2, "quiz": True, "seen": {"2_0": True}}},
}

# (endings in Vietnamese, kana results, note, [(kanji, HV head, HV ending, kana head, kana ending)])
PATTERNS = [
    (["-n", "-m"], ["ん"], "Thường kết thúc bằng ん.",
     [("山", "SƠ", "N", "さ", "ん"), ("三", "TA", "M", "さ", "ん"), ("新", "TÂ", "N", "し", "ん")]),
    (["-c", "-ch"], ["く", "き"], "Thường thêm く hoặc き.",
     [("学", "HỌ", "C", "が", "く"), ("国", "QUỐ", "C", "こ", "く"), ("石", "THẠ", "CH", "せ", "き")]),
    (["-t"], ["つ", "ち"], "Thường thêm つ hoặc ち.",
     [("出", "XUẤ", "T", "しゅ", "つ"), ("一", "NHẤ", "T", "い", "ち"), ("日", "NHẬ", "T", "に", "ち")]),
    (["-ng", "-nh"], ["う", "い"], "Thường là âm dài.",
     [("東", "ĐÔ", "NG", "と", "う"), ("生", "SI", "NH", "せ", "い")]),
]

CSS = """
.hvs .main{padding:12px 20px 12px;gap:8px}
.hvs h1{font-size:32px;line-height:1.2}
.hvs .lead{font-size:13px;line-height:1.45;margin-top:2px;text-wrap:balance}
.pat{background:#fff;border-radius:18px;border:5px solid #fff;box-shadow:0 8px 18px -8px rgba(35,48,77,.45)}
.pat.open{border-color:#23304D}
.phead{display:flex;align-items:center;gap:10px;width:100%;min-height:54px;padding:5px 8px 5px 10px;border:0;background:transparent;border-radius:14px;cursor:pointer;text-align:left}
.ends{display:flex;justify-content:flex-end;gap:4px;width:96px;flex:none}
.mk{display:inline-block;background:#FFC93C;border:2px solid #23304D;border-radius:8px;line-height:1.2}
.ends .mk{font:800 18px/1.4 'Baloo 2',sans-serif;padding:0 6px}
.to{display:flex}
.kns{display:flex;gap:4px;flex:none}
.kns .mk{width:40px;height:40px;border-radius:20px;display:grid;place-items:center;font:600 22px/1 'Klee One',serif;padding-bottom:2px}
.phead .chev{margin-left:auto;display:flex;transition:transform .25s cubic-bezier(.16,1,.3,1)}
.pat.open .chev{transform:rotate(180deg)}
.body{display:flex;flex-direction:column;padding:0 8px 8px;gap:6px;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.body .note{font-size:13px;line-height:1.45;padding:0 4px}
.ex{display:grid;grid-template-columns:44px 86px 24px minmax(0,1fr);align-items:center;gap:8px;width:100%;min-height:58px;padding:5px 8px;border:0;border-radius:14px;background:#FFF0EC;text-align:left}
button.ex{cursor:pointer}
.ex .kj{font:600 36px/1.2 'Klee One',serif;text-align:center}
.hvw{font:800 18px/1.4 'Baloo 2',sans-serif;white-space:nowrap}
.hvw .mk{padding:0 3px;margin-left:2px}
.yomi{font:600 24px/1.4 'Klee One',serif;white-space:nowrap;display:flex;align-items:center;justify-content:center;gap:3px;height:48px;background:#fff;border-radius:12px}
.yomi .mk{padding:0 5px}
.ex .flip{height:48px;display:block}
.ex .face{display:flex}
.ex .face.front{align-items:center;justify-content:center;border-radius:12px;background:#AE2D19;font:800 14px 'Baloo 2',sans-serif;color:#fff;box-shadow:inset 0 0 0 3px #AE2D19,inset 0 0 0 5px #FFC9BD}
.ex .face .yomi{width:100%}
.kun{font-size:12px;line-height:1.45;padding:0 4px}
.rest{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;text-align:center}
.rest p{font:800 18px/1.3 'Baloo 2',sans-serif}
"""

SCRIPT = r"""
state = { shown: 1, quiz: false, seen: {} };
renderVals() {
  const s = this.state;
  const out = { quiz: s.quiz, plain: !s.quiz,
    quizLabel: s.quiz ? 'Hiện âm On' : 'Thử đoán',
    quizTog: () => this.setState({ quiz: !s.quiz, seen: {} }) };
  out.closed = !s.shown;
  for (let k = 1; k <= 4; k++) {
    const on = s.shown === k;
    out['is' + k] = on;
    out['op' + k] = on ? 'open' : '';
    out['tog' + k] = () => this.setState({ shown: on ? 0 : k, seen: {} });
    for (let i = 0; i < 3; i++) {
      const id = k + '_' + i;
      out['fl' + id] = s.seen[id] ? 'on' : '';
      out['rv' + id] = () => this.setState({ seen: { ...s.seen, [id]: true } });
    }
  }
  return out;
}
"""


def _ex(k, i, kanji, hh, he, kh, ke):
    head = (f'<span class="kj" lang="ja">{kanji}</span><span class="hvw">{hh}<span class="mk">{he}</span></span>'
            f'<span class="to" aria-hidden="true">{kit.icon("next", 24, 3)}</span>')
    on = f'<span class="yomi" lang="ja">{kh}<span class="mk">{ke}</span></span>'
    plain = f'<div class="ex">{head}{on}</div>'
    quiz = (f'<button type="button" class="ex" onClick="{{{{ rv{k}_{i} }}}}" aria-label="Chữ {kanji}, {hh}{he}. Chạm để xem âm On">{head}'
            f'<span class="flip {{{{ fl{k}_{i} }}}}"><span class="flip-in"><span class="face front">Chạm để xem</span>'
            f'<span class="face back">{on}</span></span></span></button>')
    return kit.sc_if("plain", plain) + kit.sc_if("quiz", quiz, False)


def build():
    cards = ""
    for k, (ends, kana, note, examples) in enumerate(PATTERNS, 1):
        head = (f'<button type="button" class="phead" onClick="{{{{ tog{k} }}}}" aria-expanded="{{{{ is{k} }}}}">'
                '<span class="ends">' + "".join(f'<span class="mk">{e}</span>' for e in ends) + "</span>"
                f'<span class="to" aria-hidden="true">{kit.icon("next", 24, 3)}</span>'
                '<span class="kns" lang="ja">' + "".join(f'<span class="mk">{c}</span>' for c in kana) + "</span>"
                f'<span class="chev" aria-hidden="true">{kit.icon("down", 24, 2.6)}</span></button>')
        body = ('<div class="body"><p class="note">' + note + "</p>" +
                "".join(_ex(k, i, *e) for i, e in enumerate(examples)) +
                '<p class="kun">Âm Kun không đoán được theo cách này.</p></div>')
        cards += f'<section class="pat {{{{ op{k} }}}}">{head}' + kit.sc_if(f"is{k}", body, k == 1) + "</section>"
    rest = kit.sc_if("closed", '<div class="rest">' + kit.cat("read", 170, label="") + "<p>Chọn một quy tắc để xem ví dụ.</p></div>", False)
    main = ('<main class="main scroll"><div><h1>Hán Việt</h1><p class="lead">Đoán âm On từ âm Hán Việt. Đây là xu hướng, có ngoại lệ.</p></div>' +
            cards + rest + "</main>" +
            kit.footer('<button type="button" class="btn primary" onClick="{{ quizTog }}" aria-pressed="{{ quiz }}"><span>{{ quizLabel }}</span></button>'))
    return kit.page("S11 Hán Việt", main + kit.nav("HanViet"), ground=kit.GROUND["hanviet"], height=844, css=CSS, script=SCRIPT, cls="hvs")
