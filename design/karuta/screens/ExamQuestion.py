"""S17 Làm bài thi (UC18). Quiet zone: white and indigo, no cat, tilt or motion, no reading help.
Questions 1-5 are written; 6-20 are not part of this prototype and stay blank and disabled."""
import json
import kit

STATES = {
    "": {},
    "picked": {"state": {"ans": {"0": 1, "1": 1, "2": 1, "3": 2}, "flags": {"2": True, "4": True}}},
    "first": {"state": {"q": 0}},
    "last": {"state": {"q": 4}},
    "submit": {"state": {"dialog": "submit"}},
    "leave": {"state": {"dialog": "leave"}},
    "timeup": {"state": {"dialog": "timeup", "left": 0}},
}

QUESTIONS = [
    ("わたしは　まいあさ　７じ（　　）おきます。", ["で", "に", "を", "へ"]),           # に
    ("これは　わたし（　　）かばんです。", ["を", "の", "に", "で"]),                     # の
    ("きのう、としょかんで　ほんを（　　）。", ["よみます", "よみました", "よみません", "よんでください"]),  # よみました
    ("つくえの　うえに　ねこが（　　）。", ["あります", "です", "います", "します"]),       # います
    ("この　へやは（　　）、あかるいです。", ["ひろいで", "ひろいて", "ひろくで", "ひろくて"]),  # ひろくて
]

IN = "#2E3A8C"
CSS = """
.examq *,.examq *::before,.examq *::after{animation:none!important;transition:none!important}
.examq .btn:active{transform:none}
.examq .btn.primary{background:#2E3A8C;color:#fff}
.examq .btn.secondary{color:#2E3A8C;border-color:#2E3A8C}
.examq .btn:disabled{background:#fff;border-color:#C3CADB;color:#3F4C6B}
.bar{flex:none;display:flex;align-items:center;gap:12px;padding:12px 16px;background:#2E3A8C;color:#fff}
.bar .icbtn{box-shadow:none;color:#2E3A8C}
.bar .col{flex:1;display:flex;flex-direction:column}
.bar b{font:800 17px/1.25 'Baloo 2',sans-serif}
.bar span{font-size:13px}
.bar .clock{display:flex;flex-direction:column;align-items:flex-end}
.bar .clock b{font-size:28px;line-height:1.1}
.bar .clock span{font-size:12px}
.examq .bar :focus-visible{outline-color:#fff}
.examq .main{gap:12px;padding:18px 20px 22px}
.qhead{display:flex;align-items:center;justify-content:space-between;gap:12px}
.qhead h1{font-size:24px;color:#2E3A8C}
.flag{display:flex;align-items:center;gap:6px;min-height:48px;padding:0 16px;border:3px solid #2E3A8C;border-radius:24px;background:#fff;color:#2E3A8C;font:800 15px 'Baloo 2',sans-serif;cursor:pointer}
.flag[aria-pressed=true]{background:#2E3A8C;color:#fff}
.q{font:600 23px/1.9 'Klee One',serif;min-height:92px}
.opts{display:flex;flex-direction:column;gap:8px}
.examq .choice{border-radius:14px;font:600 20px/1.4 'Klee One',serif}
.examq .choice .state{font-family:'Baloo 2',sans-serif;color:#2E3A8C}
.examq .choice.is-selected{border-color:#2E3A8C;background:#E8E9FA}
.examq .choice.is-selected .mark-selected{background:#2E3A8C}
.nums{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}
.nums .btn{min-height:52px;padding:6px 10px;font-size:17px}
.ov{margin:6px -20px 0;padding:16px 20px;background:#EEF0FB;display:flex;flex-direction:column;gap:10px}
.ov h2{color:#2E3A8C}
.key{display:flex;flex-wrap:wrap;gap:4px 14px;font-size:13px;font-weight:600}
.key span{display:flex;align-items:center;gap:5px}
.grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:8px}
.cell{position:relative;height:56px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:0;padding:0;border:2px solid #5C679F;border-radius:12px;background:#fff;color:#23304D;font:800 16px/1.2 'Baloo 2',sans-serif;cursor:pointer}
.cell.done{background:#2E3A8C;border-color:#2E3A8C;color:#fff}
.cell.cur{outline:3px solid #23304D;outline-offset:2px}
.cell:disabled{cursor:default;border-style:dashed;border-color:#8A93BF;color:#3F4C6B}
.cell .ic{display:flex;height:16px;gap:2px}
.examq .scrim .dialog .btn.quiet{color:#2E3A8C}
"""

SCRIPT = r"""
state = { q: 2, ans: { 0: 1, 1: 1, 3: 2 }, flags: { 4: true }, dialog: '', left: 1905 };
QS = __QS__;
componentDidMount() {
  const end = Date.now() + this.state.left * 1000;
  this.tick = setInterval(() => {
    const left = Math.max(0, Math.round((end - Date.now()) / 1000));
    if (left !== this.state.left) this.setState(left ? { left } : { left, dialog: 'timeup' });
    if (!left) clearInterval(this.tick);
  }, 500);
}
componentWillUnmount() { clearInterval(this.tick); }
renderVals() {
  const s = this.state, q = s.q, item = this.QS[q];
  const has = n => s.ans[n] !== undefined;
  const out = {
    num: q + 1, text: item[0],
    clock: Math.floor(s.left / 60) + ':' + String(s.left % 60).padStart(2, '0'),
    flagOn: !!s.flags[q], flagLabel: s.flags[q] ? 'Đã đánh dấu' : 'Đánh dấu',
    flag: () => this.setState({ flags: { ...s.flags, [q]: !s.flags[q] } }),
    noPrev: q === 0, noNext: q === this.QS.length - 1,
    prev: () => this.setState({ q: q - 1 }), next: () => this.setState({ q: q + 1 })
  };
  item[1].forEach((t, i) => {
    out['o' + i] = t;
    out['s' + i] = s.ans[q] === i ? 'selected' : 'idle';
    out['p' + i] = () => this.setState({ ans: { ...s.ans, [q]: i } });
  });
  let done = 0, flagged = 0;
  const cells = [];
  for (let n = 0; n < 20; n++) {
    const d = has(n), f = !!s.flags[n];
    if (d) done++;
    if (f) flagged++;
    cells.push({
      n: n + 1, done: d, blank: !d, flagged: f, off: n >= this.QS.length,
      cls: (d ? 'done ' : '') + (n === q ? 'cur' : ''),
      label: 'Câu ' + (n + 1) + (d ? ', đã trả lời' : ', bỏ trống') + (f ? ', đánh dấu' : '') + (n === q ? ', đang làm' : ''),
      go: () => this.setState({ q: n })
    });
  }
  const blank = 20 - done;
  return Object.assign(out, {
    cells, done, flagged, blank,
    submitText: blank ? 'Còn ' + blank + ' câu trống, tính là sai. Nộp rồi không mở lại được.' : 'Không còn câu trống. Nộp rồi không mở lại được.',
    isSubmit: s.dialog === 'submit', isLeave: s.dialog === 'leave', isTimeup: s.dialog === 'timeup',
    askSubmit: () => this.setState({ dialog: 'submit' }), askLeave: () => this.setState({ dialog: 'leave' }),
    close: () => this.setState({ dialog: '' })
  });
}
""".replace("__QS__", json.dumps(QUESTIONS, ensure_ascii=False))


def build():
    bar = ('<header class="bar">' + kit.icbtn("close", "Rời bài thi", on="askLeave") +
           '<div class="col"><b>N5</b><span>Ngữ pháp và đọc</span></div>'
           '<div class="clock" role="timer"><b>{{ clock }}</b><span>còn lại</span></div></header>')
    flag = ('<button type="button" class="flag" onClick="{{ flag }}" aria-pressed="{{ flagOn }}">' +
            kit.icon("flag", 20, 2.4) + "<span>{{ flagLabel }}</span></button>")
    opts = "".join(kit.choice(f"{{{{ o{i} }}}}", state=f"{{{{ s{i} }}}}", on=f"p{i}").replace(
        '<span class="col">', '<span class="col" lang="ja">') for i in range(4))
    nums = ('<div class="nums">' + kit.btn("Câu trước", "secondary", on="prev", disabled="noPrev") +
            kit.btn("Câu sau", "primary", on="next", disabled="noNext") + "</div>")
    cell = ('<sc-for list="{{ cells }}" as="c" hint-placeholder-count="20">'
            '<button type="button" class="cell {{ c.cls }}" onClick="{{ c.go }}" disabled="{{ c.off }}" aria-label="{{ c.label }}">'
            '<span>{{ c.n }}</span><span class="ic">' +
            '<sc-if value="{{ c.done }}">' + kit.icon("check", 16, 3.4) + "</sc-if>" +
            '<sc-if value="{{ c.blank }}">' + kit.icon("minus", 16, 3) + "</sc-if>" +
            '<sc-if value="{{ c.flagged }}">' + kit.icon("flag", 16, 2.8) + "</sc-if>" +
            "</span></button></sc-for>")
    key = ('<p class="key"><span>' + kit.icon("check", 16, 3.4) + "Đã trả lời {{ done }}</span><span>" +
           kit.icon("flag", 16, 2.8) + "Đánh dấu {{ flagged }}</span><span>" + kit.icon("minus", 16, 3) + "Bỏ trống {{ blank }}</span></p>")
    main = ('<main class="main"><div class="qhead"><h1>Câu {{ num }}/20</h1>' + flag + "</div>"
            '<p class="small">Chọn từ đúng cho chỗ trống.</p><p class="q" lang="ja">{{ text }}</p>'
            f'<div class="opts">{opts}</div>' + nums +
            '<section class="ov"><h2>Danh sách câu</h2>' + key + f'<div class="grid">{cell}</div></section>' +
            kit.btn("Nộp phần thi", "secondary", on="askSubmit") + "</main>")
    dialogs = (
        kit.sc_if("isSubmit", kit.dialog("Nộp phần thi?", "{{ submitText }}",
                  kit.btn("Nộp phần thi", href="ExamResult.dc.html") + kit.btn("Làm tiếp", "secondary", on="close")), False) +
        kit.sc_if("isLeave", kit.dialog("Rời bài thi?", "Đồng hồ vẫn chạy khi bạn rời đi. Bỏ bài thi thì không lưu kết quả.",
                  kit.btn("Làm tiếp", on="close") + kit.btn("Nộp phần thi", "secondary", href="ExamResult.dc.html") +
                  kit.btn("Bỏ bài thi", "quiet", href="ExamRoom.dc.html")), False) +
        kit.sc_if("isTimeup", kit.dialog("Hết giờ", "Phần thi đã được nộp. Câu trống tính là sai.",
                  kit.btn("Xem kết quả", href="ExamResult.dc.html")), False))
    return kit.page("S17 Làm bài thi", bar + main + dialogs, ground="#FFFFFF", height=1066, css=CSS, script=SCRIPT, cls="examq")
