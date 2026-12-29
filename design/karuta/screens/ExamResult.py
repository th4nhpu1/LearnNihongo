"""S18 Kết quả (UC19). Estimate, two scoring areas, correct counts, question review with filters."""
import kit

STATES = {
    "": {},
    "end": {"state": {"__scrollEnd": True}},
    "wrong": {"state": {"f": "wrong", "__scrollEnd": True}},
    "blank": {"state": {"f": "blank", "__scrollEnd": True}},
    "flagged": {"state": {"f": "flag", "__scrollEnd": True}},
    "added": {"state": {"added": {"2": True}, "more": True, "__scrollEnd": True}},
}

CSS = """
.examres .main{padding:8px 20px 22px;gap:14px}
.top{display:flex;align-items:flex-end;justify-content:space-between;gap:8px}
.top h1{font-size:34px;line-height:1.15}
.top .meta{font-size:13px;color:#DCE0F8;margin-top:6px}
.top .txt{padding-bottom:14px;flex:1}
.top .cat{margin:0 0 -24px}
.score.card{--w:10px;--r:22px;border-color:#FFC93C;padding:14px 16px 16px;align-items:stretch;text-align:left;gap:14px;z-index:1}
.big{display:flex;align-items:baseline;gap:8px;justify-content:center}
.big b{font:800 68px/1.05 'Baloo 2',sans-serif;color:#2E3A8C}
.big span{font:800 19px 'Baloo 2',sans-serif}
.area{display:flex;flex-direction:column;gap:4px}
.area .l{display:flex;justify-content:space-between;gap:8px;align-items:baseline;font-weight:600}
.area .l b{font:800 21px 'Baloo 2',sans-serif}
.meter{position:relative;height:16px;border-radius:8px;background:#E2E5F4}
.meter i{position:absolute;left:0;top:0;bottom:0;border-radius:8px;background:#2E3A8C}
.meter u{position:absolute;top:-4px;bottom:-4px;width:4px;margin-left:-2px;background:#23304D;border:1px solid #fff;border-radius:2px}
.area .m{font-size:13px}
.note{display:flex;gap:10px;background:#FFC93C;color:#23304D;border-radius:16px;padding:12px 14px;font-weight:600}
.counts{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}
.counts .card{min-height:128px;--k:30px;justify-content:flex-end;padding:40px 4px 10px;gap:2px}
.counts b{font:800 28px/1.1 'Baloo 2',sans-serif}
.counts span.n{font:700 13px/1.3 'Baloo 2',sans-serif;min-height:34px;display:flex;align-items:center;text-wrap:balance}
.counts span.t{font-size:12px}
.examres h2{font-size:22px;margin-top:10px}
.examres .seg button{color:#23304D;font-size:15px;padding:0 4px;white-space:nowrap}.examres .seg button[aria-pressed=true]{color:#fff}
.qa{flex:none;background:#fff;color:#23304D;border-radius:18px;overflow:hidden}
.qa.quietq{background:#232D6E;color:#fff;border:2px solid #8F9AD6}
.qtop{display:flex;align-items:center;gap:10px;width:100%;min-height:60px;padding:8px 12px;border:0;background:transparent;color:inherit;font:inherit;text-align:left;cursor:pointer}
.qtop .col{flex:1;min-width:0;display:flex;flex-direction:column;gap:2px}
.qh{display:flex;align-items:center;flex-wrap:wrap;gap:6px;font-size:13px;font-weight:600}
.chip{display:flex;align-items:center;gap:4px;padding:2px 9px 2px 7px;border-radius:14px;font:800 13px/1.5 'Baloo 2',sans-serif;white-space:nowrap}
.ok{background:#DDF4E8;color:#12663F}.no{background:#FDE7E3;color:#AE2D19}.none{border:2px dashed #3F4C6B}.flg{background:#23304D;color:#fff}
.stem{display:flex;align-items:baseline;flex-wrap:wrap;gap:6px;font-weight:600}
.stem .word{font-size:24px;justify-content:flex-start}
.jv{font:600 18px/1.6 'Klee One',serif}
.turn{display:flex;flex:none;transform:rotate(0deg);transition:transform .2s cubic-bezier(.16,1,.3,1)}
.qtop[aria-expanded=true] .turn{transform:rotate(180deg)}
.qbody{display:flex;flex-direction:column;gap:8px;padding:10px 14px 14px;background:#fff;color:#23304D;border-top:2px solid #E2E5F4}
.ans{display:grid;grid-template-columns:96px minmax(0,1fr);align-items:baseline;row-gap:2px;margin:0}
.ans dt{font-size:13px}.ans dd{margin:0}
.ans .right{color:#12663F}
.examres .qa .btn{min-height:48px;font-size:16px}
.qa .btn[aria-pressed=true]{background:#DDF4E8;border-color:#12663F;color:#12663F}
.lessonlink{display:flex;align-items:center;gap:4px;align-self:flex-start;min-height:48px;font:800 15px 'Baloo 2',sans-serif;text-decoration:underline;text-underline-offset:4px}
.script{background:#FFEFD6;border-radius:12px;padding:8px 12px;display:flex;align-items:center;gap:10px}
.script p{flex:1}
.examres .main>.btn.quiet{color:#fff}
"""

SCRIPT = r"""
state = { f: 'all', added: {}, more: false, open: { 2: true } };
renderVals() {
  const s = this.state, out = {};
  for (const k of ['all', 'wrong', 'blank', 'flag']) {
    out[k + 'On'] = s.f === k;
    // a filtered list shows its answers straight away
    out[k + 'Pick'] = () => this.setState({ f: k, open: k === 'all' ? { 2: true } : {} });
  }
  const tags = { 1: ['right'], 2: ['wrong'], 3: ['blank'], 4: ['wrong', 'flag'], 5: ['right'] };
  for (let k = 1; k <= 5; k++) {
    out['show' + k] = (s.f === 'all' || tags[k].includes(s.f)) && (k < 5 || s.more);
    const on = !!s.added[k];
    out['a' + k + 'On'] = on;
    out['a' + k + 'Label'] = on ? 'Đã thêm vào thẻ ôn' : 'Thêm vào thẻ ôn';
    const open = s.open[k] ?? (s.f !== 'all' && tags[k].includes(s.f));
    out['e' + k] = open;
    out['t' + k] = () => this.setState({ open: { ...s.open, [k]: !open } });
    out['a' + k] = () => this.setState({ added: { ...s.added, [k]: !on } });
  }
  out.canMore = s.f === 'all' && !s.more;
  out.showMore = () => this.setState({ more: true });
  return out;
}
"""

CHIPS = {
    "right": ("ok", "check", "Đúng"), "wrong": ("no", "cross", "Chưa đúng"),
    "blank": ("none", "minus", "Bỏ trống"), "flag": ("flg", "flag", "Đánh dấu"),
}


def _chip(k):
    cls, ic, label = CHIPS[k]
    return f'<span class="chip {cls}">{kit.icon(ic, 15, 3.2)}{label}</span>'


def _ja(t):
    return f'<span class="jv" lang="ja">{t}</span>'


def _q(k, sec, num, tags, stem, mine, right, explain, add=True, extra=""):
    btn = (f'<button type="button" class="btn secondary" onClick="{{{{ a{k} }}}}" aria-pressed="{{{{ a{k}On }}}}">'
           f'{{{{ a{k}Label }}}}</button>') if add else ""
    you = _ja(mine) if mine else "Bỏ trống"
    quiet = " quietq" if tags == ["right"] else ""
    head = (f'<button type="button" class="qtop" onClick="{{{{ t{k} }}}}" aria-expanded="{{{{ e{k} }}}}"><span class="col">'
            '<span class="qh">' + "".join(_chip(t) for t in tags) + f'<span>{sec}, câu {num}</span></span>'
            f'<span class="stem">{stem}</span></span><span class="turn">{kit.icon("down", 22, 3)}</span></button>')
    body = (f'<div class="qbody"><dl class="ans"><dt>Bạn chọn</dt><dd>{you}</dd><dt>Đáp án đúng</dt><dd class="right">{_ja(right)}</dd></dl>'
            f'<p class="small">{explain}</p>{extra}{btn}</div>')
    return kit.sc_if(f"show{k}", f'<article class="qa{quiet}">{head}' + kit.sc_if(f"e{k}", body, k == 2) + "</article>", k < 5)


def _area(name, got, top, low):
    return (f'<div class="area"><div class="l"><span>{name}</span><b>{got}/{top}</b></div>'
            f'<div class="meter" aria-hidden="true"><i style="width:{got * 100 / top:.1f}%"></i><u style="left:{low * 100 / top:.1f}%"></u></div>'
            f'<span class="m">Tối thiểu {low}, đã vượt</span></div>')


def build():
    head = ('<div class="top"><div class="txt"><h1>Ước tính: đạt</h1>'
            '<p class="meta">N5, toàn bài, Đề 1<br>29/12/2026, lần làm lại</p></div>' + kit.cat("happy", 96) + "</div>")
    score = ('<section class="card score"><p class="big"><b>120</b><span>/180 ước tính</span></p>' +
             _area("Kiến thức ngôn ngữ và đọc", 78, 120, 38) + _area("Nghe", 42, 60, 19) +
             '<p class="small center">Mốc đỗ N5: 80/180 và đủ điểm tối thiểu cả hai nhóm.</p></section>')
    note = ('<p class="note">' + kit.icon("warn", 24, 2.4) +
            "<span>Điểm JLPT thật có thể chênh lệch đáng kể. Ước tính quy đổi từ số câu đúng của từng nhóm.</span></p>")
    count = lambda sk, name, val, used: (f'<div class="card small sk-{sk}">{kit.kana(sk)}<span class="n">{name}</span>'
                                         f'<b>{val}</b><span class="t">{used} phút</span></div>')
    counts = ('<h2>Câu đúng theo phần</h2><div class="counts">' + count("vocab", "Từ vựng và kanji", "14/20", 17) +
              count("grammar", "Ngữ pháp và đọc", "12/20", 38) + count("listening", "Nghe", "7/10", 30) + "</div>")
    seg = kit.segmented([("Tất cả", "{{ allOn }}", "allPick"), ("Sai", "{{ wrongOn }}", "wrongPick"),
                         ("Bỏ trống", "{{ blankOn }}", "blankPick"), ("Đánh dấu", "{{ flagOn }}", "flagPick")], "Lọc câu")
    lesson = '<a class="lessonlink" href="Lesson1.dc.html">Xem bài 1' + kit.icon("next", 18, 3) + "</a>"
    w = lambda *c: kit.word(list(c))
    qs = (
        _q(1, "Từ vựng", 1, ["right"], "<span>Cách đọc của</span>" + w(("学", "HỌC"), ("生", "SINH")), "がくせい", "がくせい",
           "学生 (HỌC SINH) đọc là がくせい: sinh viên, học sinh.") +
        _q(2, "Từ vựng", 2, ["wrong"], "<span>Cách đọc của</span>" + w(("先", "TIÊN"), ("生", "SINH")), "せんせ", "せんせい",
           "生 (SINH) ở đây đọc dài là せい, đừng bỏ い.", extra=lesson) +
        _q(3, "Từ vựng", 3, ["blank"], "<span>Chữ Hán của</span>" + _ja("やま"), "", "山",
           "山 (SƠN) là núi. 川 (XUYÊN) là sông.") +
        _q(4, "Ngữ pháp", 1, ["wrong", "flag"], _ja("まいあさ　７じ（　）おきます。"), "で", "に",
           "Mốc thời gian cụ thể đi với trợ từ に. で chỉ nơi diễn ra hành động.", add=False) +
        _q(5, "Nghe", 1, ["right"], _ja("いま　なんじですか。"), "４じ", "４じ", "４じ đọc là よじ, không đọc よんじ.", add=False,
           extra='<div class="script">' + _ja("A：いま　なんじですか。<br>B：よじです。") + '<span style="flex:1"></span>' +
           kit.icbtn("replay", "Nghe lại đoạn hội thoại") + "</div>"))
    more = kit.sc_if("canMore", kit.btn("Xem thêm câu", "quiet", on="showMore"))
    body = (kit.topbar(close="ExamRoom.dc.html") + '<main class="main scroll">' + head + score + note + counts +
            "<h2>Xem lại câu hỏi</h2>" + seg + qs + more + "</main>" +
            kit.footer(kit.btn("Về phòng thi", href="ExamRoom.dc.html")))
    return kit.page("S18 Kết quả", body, ground=kit.GROUND["exam"], height=844, css=CSS, script=SCRIPT, cls="examres dark")
