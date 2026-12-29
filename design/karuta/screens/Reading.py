"""S13 Đọc (UC16). A purple reading card with tappable words, translation toggle and one question."""
import kit

STATES = {
    "": {},
    "word": {"state": {"word": 3, "open": {"3": True}}},
    "kana-word": {"state": {"word": 4}},
    "translation": {"state": {"tr": True}},
    "picked": {"state": {"ans": 1}},
    "right": {"state": {"ans": 0, "done": True}},
    "wrong": {"state": {"ans": 1, "done": True, "tr": True, "word": 1, "open": {"1": True}}},
    "end": {"state": {"__scrollEnd": True}},
    "wrong-end": {"state": {"ans": 1, "done": True, "__scrollEnd": True}},
}

CSS = """
.reading .topbar{padding-top:10px}
.reading .main{padding:10px 20px 20px;gap:12px}
.reading .btn.quiet{align-self:center}
.passage.card.hero{--w:10px;--k:46px;padding:12px 10px 8px;align-items:stretch;justify-content:flex-start;text-align:left}
.passage h1{font-size:21px;line-height:1.3;padding-right:52px;min-height:40px;display:flex;align-items:center}
.passage .jp.hv{font-size:22px;line-height:48px;margin-top:4px;padding:0}
.passage .jp.hv .k{height:48px;line-height:48px}
.passage .jp.hv .h{top:44px;font-size:11px;line-height:14px}
.sent{display:block;border:3px solid transparent;border-radius:12px;padding:4px 2px 11px}
.sent.key{border:3px dashed #12663F;background:#DDF4E8}
.keytag{display:none;align-items:center;gap:4px;font:700 12px/1.6 'Be Vietnam Pro',sans-serif;color:#12663F;padding:17px 4px 0}
.sent.key .keytag{display:flex}
.jp .k.sel{background:#E4D3FA}
/* a selected word with Hán Việt: the highlight also covers the label under it */
.passage .jp.hv .k.sel:has(.h){z-index:0;border-radius:6px 6px 0 0}
.passage .jp.hv .k.sel:has(.h)::after{content:"";position:absolute;left:0;right:0;top:100%;height:16px;background:#E4D3FA;border-radius:0 0 6px 6px;z-index:-1}
.gloss{min-height:92px;margin-top:6px;padding:8px 12px;border-radius:14px;background:#F1E8FC;display:flex;flex-direction:column;justify-content:center}
.gloss .top{display:flex;align-items:baseline;gap:10px;flex-wrap:wrap}
.gloss .top b{font:600 24px/1.4 'Klee One',serif}
.gloss .top span{font:600 15px/1.4 'Klee One',serif}
.gloss .top .hvl{font:800 14px/1.4 'Baloo 2',sans-serif;color:#6A34AD}
.gloss .mean{display:flex;align-items:center;justify-content:space-between;gap:8px}
.gloss .mean a{display:flex;align-items:center;min-height:48px;margin:-8px 0 -10px;font:800 15px 'Baloo 2',sans-serif;text-decoration:underline;text-underline-offset:4px;white-space:nowrap}
.gloss .hint{font-size:13px;text-align:center}
.trbtn{display:flex;align-items:center;justify-content:center;min-height:48px;margin-top:4px;border:0;background:transparent;font:800 16px 'Baloo 2',sans-serif;text-decoration:underline;text-underline-offset:4px;cursor:pointer}
.vi{font-size:14px;line-height:1.5;padding:0 4px 4px}
.quiz{display:flex;flex-direction:column;gap:8px}
.quiz h2{font-size:21px}
.quiz .choice{min-height:52px}
.quiz .choice .col .state{display:block;font-size:13px}
.quiz .choice .col .state:empty{display:none}
.quiz .choice.is-wrong .state{color:#AE2D19}.quiz .choice.is-correct .state{color:#12663F}
.fb{display:flex;gap:10px;align-items:flex-start;padding:10px 12px;border-radius:14px;background:#fff;border:3px solid #12663F;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.fb.no{border-color:#AE2D19}
.fb>svg{color:#12663F;margin-top:2px}.fb.no>svg{color:#AE2D19}
.fb b{font:800 18px/1.3 'Baloo 2',sans-serif;display:block}
.fb p{font-size:13px;line-height:1.5}
.fb .ja{display:block;font-size:15px}
"""

# word id: (surface, reading, Hán Việt line, meaning)
WORDS = {
    1: ("私", "わたし", "TƯ", "tôi"),
    2: ("ベトナム人", "ベトナムじん", "NHÂN (chữ 人)", "người Việt Nam"),
    3: ("大学生", "だいがくせい", "ĐẠI HỌC SINH", "sinh viên đại học"),
    4: ("どうぞよろしく", "", "", "rất mong được giúp đỡ (lời chào khi mới gặp)"),
}

SCRIPT = r"""
state = { open: {}, word: 0, tr: false, ans: -1, done: false };
componentDidMount() { if (this.state.done) document.fonts.ready.then(() => this.reveal(false)); }
// after checking: the answer sentence and the feedback in one view, the sentence first if both do not fit
reveal(smooth) {
  const m = document.querySelector('.reading .main'), key = m && m.querySelector('.sent.key'), fb = m && (m.querySelector('.again') || m.querySelector('.fb'));
  if (!key || !fb) return;
  const at = e => e.getBoundingClientRect(), base = at(m).top - m.scrollTop;
  const top = Math.min(at(key).top - base - 8, at(fb).bottom - base - m.clientHeight + 12);
  const still = !smooth || window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  m.scrollTo({ top: Math.max(0, top), behavior: still ? 'auto' : 'smooth' });
}
renderVals() {
  const s = this.state;
  const out = {};
  for (let k = 1; k <= 4; k++) {
    const sel = s.word === k;
    out['g' + k] = sel;
    out['sel' + k] = sel ? 'sel' : '';
    out['p' + k] = sel;
    out['f' + k] = (s.open || {})[k] ? '' : 'off';
    out['t' + k] = () => this.setState({ word: sel ? 0 : k, open: { ...(s.open || {}), [k]: !sel } });
  }
  out.noWord = !s.word && !s.done;
  out.gl = !!s.word || !s.done;
  out.tr = s.tr;
  out.trLabel = s.tr ? 'Ẩn bản dịch' : 'Xem bản dịch';
  out.trTog = () => this.setState({ tr: !s.tr });
  for (let i = 0; i < 3; i++) {
    const on = s.ans === i, good = i === 0;
    out['s' + i] = !s.done ? (on ? 'selected' : 'idle') : good ? 'correct' : on ? 'wrong' : 'idle';
    out['n' + i] = !s.done ? '' : good && on ? 'Bạn chọn, đúng' : good ? 'Đáp án đúng' : on ? 'Bạn chọn' : '';
    out['pick' + i] = () => this.setState({ ans: i });
  }
  out.done = s.done; out.todo = !s.done;
  out.noPick = s.ans < 0;
  out.right = s.done && s.ans === 0;
  out.wrong = s.done && s.ans > 0;
  out.keyCls = s.done ? 'key' : '';
  out.check = () => { this.setState({ done: true, word: 0, tr: false }); setTimeout(() => this.reveal(true), 60); };
  out.reread = () => { this.setState({ done: false, ans: -1, tr: false, word: 0, open: {} }); document.querySelector('.reading .main').scrollTop = 0; };
  return out;
}
"""


def _w(k, chars):
    """One tappable word, built like kit.Ja's hv markup; Hán Việt under each kanji."""
    surface, reading = WORDS[k][0], WORDS[k][1]
    base = kit.hv_base(chars, 11)  # 11px: .passage .jp.hv .h
    rt = f'<span class="rt {{{{ f{k} }}}}">{reading}</span>' if reading else ""
    return (f'<button type="button" class="k {{{{ sel{k} }}}}" onClick="{{{{ t{k} }}}}" aria-pressed="{{{{ p{k} }}}}" '
            f'aria-label="{surface}, xem cách đọc và nghĩa">{rt}<span class="base">{base}</span></button>')


def _choice(i, text):
    html = kit.choice(f'{text}<span class="state">{{{{ n{i} }}}}</span>', state=f"{{{{ s{i} }}}}", on=f"pick{i}", disabled="done")
    return html[:html.index('<span class="state state-selected">')] + "</button>"


def build():
    passage = ('<div class="jp hv" lang="ja"><span class="sent plain">はじめまして。</span>'
               '<span class="sent">' + _w(1, [("私", "TƯ")]) + 'はリンです。</span>'
               '<span class="sent {{ keyCls }}">' + _w(2, [("ベトナム", None), ("人", "NHÂN")]) + 'の' +
               _w(3, [("大", "ĐẠI"), ("学", "HỌC"), ("生", "SINH")]) + 'です。' +
               f'<span class="keytag" lang="vi">{kit.icon("flag", 14, 2.6)}Câu trả lời nằm ở đây</span></span>'
               '<span class="sent plain">' + _w(4, [("どうぞよろしく", None)]) + '。</span></div>')
    gloss = ""
    for k, (surface, reading, hv, meaning) in WORDS.items():
        hvl = f'<span class="hvl" lang="vi">{hv or "Không có âm Hán Việt"}</span>'
        rd = f'<span lang="ja">{reading}</span>' if reading else ""
        gloss += kit.sc_if(f"g{k}", f'<div class="top"><b lang="ja">{surface}</b>{rd}{hvl}</div>'
                           f'<div class="mean"><p>{meaning}</p><a href="Detail.dc.html">Chi tiết</a></div>', False)
    gloss = kit.sc_if("gl", '<div class="gloss" role="status">' + gloss +
                      kit.sc_if("noWord", '<p class="hint">Chạm vào từ gạch chân để xem cách đọc và nghĩa.</p>') + "</div>")
    tr = ('<button type="button" class="trbtn" onClick="{{ trTog }}" aria-expanded="{{ tr }}">{{ trLabel }}</button>' +
          kit.sc_if("tr", '<p class="vi">Rất vui được gặp bạn. Tôi là Linh, sinh viên đại học người Việt Nam. Rất mong được giúp đỡ.</p>', False))
    card = kit.card("hero", "reading", "<h1>Đọc: Linh tự giới thiệu</h1>" + passage + gloss + tr, cls="passage")
    fb = lambda cls, ic, head: (f'<div class="fb {cls}" role="status">{kit.icon(ic, 24, 3.2)}<div><b>{head}</b>'
                                '<p><span lang="ja" class="ja">ベトナム人の大学生です。</span> Là sinh viên đại học người Việt Nam.</p></div></div>')
    quiz = ('<section class="quiz"><h2>Linh là ai?</h2>' + _choice(0, "Sinh viên đại học người Việt Nam") +
            _choice(1, "Giáo viên người Nhật") + _choice(2, "Giáo viên người Việt Nam") +
            kit.sc_if("right", fb("", "check", "Đúng"), False) + kit.sc_if("wrong", fb("no", "cross", "Chưa đúng"), False) +
            kit.sc_if("wrong", kit.btn("Đọc lại", "quiet", on="reread", icon_name="replay", cls="again"), False) + "</section>")
    foot = kit.footer(kit.sc_if("todo", kit.btn("Kiểm tra", on="check", disabled="noPick")) +
                      kit.sc_if("done", kit.btn("Tiếp tục", href="Lesson1.dc.html"), False))
    body = kit.topbar(close="Lesson1.dc.html") + '<main class="main scroll">' + card + quiz + "</main>" + foot
    return kit.page("S13 Đọc", body, ground=kit.SKILLS["reading"][3], height=844, css=CSS, script=SCRIPT, cls="reading")
