"""S12 Cá nhân (UC12, UC13, UC14). Progress, skills, exam history, voice status, settings, backup."""
import kit

STATES = {
    "": {},
    "end": {"state": {"__scrollEnd": True}},
    "restore": {"state": {"dialog": True, "__scrollEnd": True}},
    "mid": {"state": {"__scroll": 140}},
    "restored": {"state": {"restored": True}},
    "restored-end": {"state": {"restored": True, "__scrollEnd": True}},
    "exported": {"state": {"exported": True, "slow": True, "rem": False, "furi": True, "per": 60, "__scrollEnd": True}},
    "no-voice": {"props": {"coGiong": False, "coNhanDang": False}, "state": {"__scrollEnd": True}},
    "empty": {"props": {"coDuLieu": False}},
    "empty-end": {"props": {"coDuLieu": False}, "state": {"__scrollEnd": True}},
}

CSS = """
.profile .main{gap:10px;padding:20px 20px 20px}
.profile h1{font-size:38px;line-height:1.1}
.profile h2{font-size:21px;margin-top:10px}
.peek{position:relative;z-index:2;align-self:flex-end;margin:-52px 14px -24px 0}
.peek .cat{margin-bottom:-16px}
.board{display:grid;grid-template-columns:minmax(0,1.15fr) minmax(0,1fr);gap:8px}
.due.card{grid-row:span 2;--w:10px;--r:22px;--k:34px;gap:0;padding:12px 8px}
.due .num{font-size:64px;line-height:1.05;margin-top:36px}
.due .l{font:800 17px 'Baloo 2',sans-serif}
.due .go{display:flex;align-items:center;gap:4px;margin-top:6px;font:700 13px 'Be Vietnam Pro',sans-serif;color:#12663F;text-decoration:underline;text-underline-offset:4px}
.tile{display:flex;align-items:flex-end;gap:10px;border-radius:18px;background:#12663F;color:#fff;padding:8px 14px 12px;min-height:86px}
.tile b{font:800 36px/1.1 'Baloo 2',sans-serif}
.tile span{font-size:13px;font-weight:600;line-height:1.35}
.tile.y{background:#FFC93C;color:#23304D}
.exams{display:flex;align-items:center;gap:10px;background:#fff;border-radius:18px;padding:10px 14px;min-height:64px}
.exams .col{flex:1;display:flex;flex-direction:column}
.exams b{font:800 17px/1.3 'Baloo 2',sans-serif}
.lhead{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-top:10px}
.profile .lhead h2{margin:0}
.lhead .prog{display:flex;align-items:center;gap:8px;font:800 15px 'Baloo 2',sans-serif}
.lhead .pips i{width:12px;height:20px;border-radius:3px}
.stack.card{--w:5px;--k:30px;align-items:stretch;text-align:left;padding:10px 12px;gap:8px}
.stack b.t{font:800 17px/1.3 'Baloo 2',sans-serif;min-height:28px}
.stack .kana.second{right:44px;background:#E8452F}
.sbar{display:flex;gap:3px;height:14px}
.sbar i{border-radius:6px}
.skey{display:flex;justify-content:space-between;font-size:13px}
.skey b{font:800 17px 'Baloo 2',sans-serif}
.skills{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}
.sk.card{--w:5px;--k:30px;justify-content:flex-end;min-height:126px;padding:46px 4px 8px;gap:0}
.sk b{font:800 26px/1.15 'Baloo 2',sans-serif;color:var(--tx)}
.sk .n{font:800 15px 'Baloo 2',sans-serif}
.sk .s{font-size:12px;line-height:1.35}
.panel{background:#fff;border-radius:22px;padding:2px 14px}
.line{display:flex;align-items:center;gap:10px;min-height:64px;padding:6px 0;border-bottom:2px solid #DDF0E7}
.panel>:last-child{border-bottom:0}
.line>.col{flex:1;display:flex;flex-direction:column;min-width:0}
.line b.t{font:800 16px/1.3 'Baloo 2',sans-serif}
.device{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px 12px;padding:10px 0 0}
.device div{display:flex;flex-direction:column;font-size:13px;line-height:1.4}
.ok,.miss{display:flex;align-items:center;gap:5px;font-weight:700;white-space:nowrap;color:#12663F}
.miss{color:#AE2D19}
.warn{display:flex;gap:10px;background:#FFC93C;border-radius:16px;padding:10px 14px;font-weight:600}
.panel .btn.quiet{width:100%;color:#12663F}
label.line{cursor:pointer}
.profile .seg{background:#DDF0E7;flex:none;width:220px;padding:2px}
.profile .seg button{font-size:15px}
.profile input[type=time]{height:48px;width:100px;border:3px solid #3F4C6B;border-radius:14px;background:#fff;color:#23304D;padding:0 6px;font:800 16px 'Baloo 2',sans-serif}
.step{display:flex;align-items:center;gap:6px}
.step b{min-width:40px;text-align:center;font:800 21px 'Baloo 2',sans-serif}
.step .icbtn{background:#DDF0E7;box-shadow:none}
.backup{display:flex;flex-direction:column;gap:10px;background:#12663F;color:#fff;border-radius:22px;padding:14px}
.backup .d{font:800 19px/1.3 'Baloo 2',sans-serif}
.backup .msg{display:flex;gap:8px;align-items:center;background:#fff;color:#12663F;border-radius:14px;padding:10px 12px;font-weight:700}
.backup .two{display:grid;grid-template-columns:minmax(0,1.4fr) minmax(0,1fr);gap:8px}
.backup .two .btn{font-size:16px;padding:6px 8px}
.profile .backup .btn.quiet{color:#fff}
.backup :focus-visible{outline-color:#FFC93C}
.backup .why{font-size:13px;margin-top:-4px}
.cmp{display:grid;grid-template-columns:minmax(0,1.2fr) 1fr 1fr;gap:4px 8px;font-size:13px;align-items:baseline}
.cmp b{font:800 17px 'Baloo 2',sans-serif;text-align:right}
.cmp em{font-style:normal;font-weight:700;text-align:right}
.blankp{display:flex;flex-direction:column;align-items:center;gap:12px;text-align:center;background:#fff;border-radius:22px;padding:22px 18px}
.blankp .btn{align-self:stretch}
"""

SCRIPT = r"""
state = { rem: true, furi: false, slow: false, time: '20:00', per: 50, dialog: false, restored: false, exported: false };
focusOn(sel) { setTimeout(() => { const e = document.querySelector(sel); e && e.focus({ preventScroll: true }); }, 0); }
close() { this.setState({ dialog: false }); this.focusOn('.backup .ask'); }
// after exporting or restoring: scroll just enough to show the message, and Hoàn tác with it
showMsg() {
  setTimeout(() => {
    const m = document.querySelector('.profile .main'), msg = m && m.querySelector('.backup .msg');
    if (!msg) return;
    const last = m.querySelector('.backup .undo') || msg, M = m.getBoundingClientRect();
    const top = msg.getBoundingClientRect().top - M.top - 12, bottom = last.getBoundingClientRect().bottom - M.bottom + 12;
    const by = top < 0 ? top : bottom > 0 ? bottom : 0;
    const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (by) m.scrollBy({ top: by, behavior: still ? 'auto' : 'smooth' });
  }, 60);
}
componentDidMount() {
  this.esc = e => { if (e.key === 'Escape' && this.state.dialog) this.close(); };
  document.addEventListener('keydown', this.esc);
  if (this.state.dialog) this.focusOn('.dialog .safe');
}
componentWillUnmount() { document.removeEventListener('keydown', this.esc); }
renderVals() {
  const s = this.state;
  const voice = this.props.coGiong ?? true, rec = this.props.coNhanDang ?? true, own = this.props.coDuLieu ?? true;
  const data = own || s.restored;
  // restored: the figures of the backup shown in the dialog; undo brings the learner's own back
  const v = s.restored
    ? { due: 12, days: 3, deck: 30, attempts: 2, latest: '12/20 câu đúng, 22/12/2026', fresh: 8, learning: 22, parts: 1, gram: 0 }
    : own
      ? { due: 18, days: 5, deck: 42, attempts: 3, latest: '120/180 ước tính, 29/12/2026', fresh: 10, learning: 32, parts: 2, gram: 1 }
      : { days: 0, deck: 0, attempts: 0 };
  return {
    ...v, data, noData: !data, one: v.parts === 1, two: v.parts === 2,
    voice, noVoice: !voice, rec, noRec: !rec,
    rem: s.rem, remTog: () => this.setState({ rem: !s.rem }),
    furi: s.furi, furiTog: () => this.setState({ furi: !s.furi }),
    time: s.time, timeSet: e => this.setState({ time: e.target.value }),
    isSlow: s.slow, isNorm: !s.slow, slow: () => this.setState({ slow: true }), norm: () => this.setState({ slow: false }),
    per: s.per, noLess: s.per <= 10, noMore: s.per >= 200,
    less: () => this.setState({ per: s.per - 10 }), more: () => this.setState({ per: s.per + 10 }),
    dialog: s.dialog, ask: () => { this.setState({ dialog: true }); this.focusOn('.dialog .safe'); }, cancel: () => this.close(),
    restore: () => { this.setState({ dialog: false, restored: true, exported: false }); this.focusOn('.backup .undo'); this.showMsg(); },
    restored: s.restored, undo: () => this.setState({ restored: false }),
    exported: s.exported, doExport: () => { this.setState({ exported: true }); this.showMsg(); },
    backupLine: s.exported ? 'Sao lưu gần nhất: 29/12/2026' : data ? 'Sao lưu gần nhất: 22/12/2026' : 'Chưa có bản sao lưu'
  };
}
"""


def _sk(skill, val, name, sub, wide=False):
    return (f'<div class="card small sk sk-{skill}{" wide" if wide else ""}">{kit.kana(skill)}<b>{val}</b>'
            f'<span class="n">{name}</span><span class="s">{sub}</span></div>')


def _status(hole, neg, name, yes="Đã có", no="Chưa có"):
    return (f'<div><span>{name}</span>' +
            kit.sc_if(hole, f'<span class="ok">{kit.icon("check", 18, 3)}{yes}</span>') +
            (kit.sc_if(neg, f'<span class="miss">{kit.icon("cross", 18, 3)}{no}</span>', False) if neg else "") + "</div>")


def build():
    progress = (
        '<div class="peek">' + kit.cat("peek", 104, label="") + "</div>"
        '<div class="board"><a class="card due sk-vocab" href="Review.dc.html">' + kit.kana("vocab") +
        '<span class="num">{{ due }}</span><span class="l">thẻ đến hạn</span><span class="go">Ôn ngay' + kit.icon("next", 16, 3) + "</span></a>"
        '<div class="tile"><b>{{ days }}</b><span>ngày<br>đã học</span></div>'
        '<div class="tile y"><b>{{ deck }}</b><span>thẻ trong<br>bộ ôn</span></div></div>'
        '<a class="exams" href="ExamRoom.dc.html"><span class="col"><b>{{ attempts }} lần thi thử đã làm</b>'
        '<span class="small muted">Gần nhất: {{ latest }}</span></span>' + kit.icon("next", 22, 2.8) + "</a>")
    cards = ('<div class="card small sk-vocab stack">' + kit.kana("vocab") +
             '<span class="kana second" lang="ja" aria-hidden="true">じ</span><b class="t">Từ vựng và kanji</b>'
             '<div class="sbar" aria-hidden="true"><i style="flex:{{ fresh }};background:#C3CADB"></i><i style="flex:{{ learning }};background:#1FA36B"></i></div>'
             '<div class="skey"><span><b>{{ fresh }}</b> mới</span><span><b>{{ learning }}</b> đang học</span><span><b>0</b> đã thuộc</span></div></div>')
    skills = ('<div class="lhead"><h2>Bài 1</h2><span class="prog">' + kit.sc_if("two", kit.pips(2, 8, label="Đã xong 2 trên 8 phần") + "2/8 phần") +
              kit.sc_if("one", kit.pips(1, 8, label="Đã xong 1 trên 8 phần") + "1/8 phần", False) + '</span></div><p class="small">Bài đã hoàn thành: 0</p>' + cards + '<div class="skills">' +
              _sk("grammar", "{{ gram }}/1", "Ngữ pháp", "mẫu câu") + _sk("exercise", "0/8", "Bài tập", "câu") +
              _sk("reading", "0/1", "Đọc", "bài đọc") + _sk("listening", "0/1", "Nghe", "bài nghe") +
              _sk("speaking", "0/5", "Nói", "câu đã luyện") + _sk("writing", "0/4", "Viết", "chữ đã tập") + "</div>")
    empty = ('<div class="blankp">' + kit.cat("sleep", 180) + "<h2>Chưa có tiến độ</h2><p>Số liệu hiện sau khi bạn học phần đầu tiên.</p>" +
             kit.btn("Vào bài 1", href="Lesson1.dc.html") + "</div>")
    warn = lambda hole, text: kit.sc_if(hole, f'<p class="warn" role="status">{kit.icon("warn", 24, 2.4)}<span>{text}</span></p>', False)
    sw = lambda title, sub, c, on, mid="": (f'<div class="line"><span class="col"><b class="t">{title}</b><span class="small muted">{sub}</span></span>{mid}'
                                            f'<label class="swrow"><input type="checkbox" class="sw" role="switch" aria-label="{title}" checked="{{{{ {c} }}}}" onChange="{{{{ {on} }}}}"></label></div>')
    step = ('<div class="step">' +
            f'<button type="button" class="icbtn" onClick="{{{{ less }}}}" disabled="{{{{ noLess }}}}" aria-label="Bớt 10 thẻ">{kit.icon("minus")}</button>'
            '<b>{{ per }}</b>' +
            f'<button type="button" class="icbtn" onClick="{{{{ more }}}}" disabled="{{{{ noMore }}}}" aria-label="Thêm 10 thẻ">{kit.icon("plus")}</button></div>')
    settings = ('<h2>Cài đặt</h2><div class="panel">' +
                sw("Nhắc học", "Mỗi ngày một lần", "rem", "remTog",
                   '<input type="time" aria-label="Giờ nhắc" value="{{ time }}" onChange="{{ timeSet }}">') +
                sw("Luôn hiện furigana", "Tắt: chạm vào chữ Hán để xem", "furi", "furiTog") +
                '<div class="line"><span class="col"><b class="t">Tốc độ đọc</b></span>' +
                kit.segmented([("Bình thường", "{{ isNorm }}", "norm"), ("Nghe chậm", "{{ isSlow }}", "slow")], "Tốc độ đọc") + "</div>"
                '<div class="line"><span class="col"><b class="t">Số thẻ mỗi phiên</b></span>' + step + "</div></div>")
    device = ('<h2>Giọng nói và quyền</h2>' +
              warn("noVoice", "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.") +
              warn("noRec", "Chưa có gói nhận dạng tiếng Nhật. Vẫn ghi âm và nghe lại được.") +
              '<div class="panel"><div class="device">' + _status("voice", "noVoice", "Giọng đọc tiếng Nhật") +
              _status("rec", "noRec", "Nhận dạng giọng nói") +
              _status("true", None, "Quyền micro", "Đã cho phép") + _status("true", None, "Quyền thông báo", "Đã cho phép") +
              "</div>" + kit.btn("Mở cài đặt Android", "quiet") + "</div>")
    msg = lambda t: f'<p class="msg" role="status">{kit.icon("check", 20, 3)}<span>{t}</span></p>'
    backup = ('<h2>Sao lưu</h2><section class="backup"><p class="d">{{ backupLine }}</p>' +
              kit.sc_if("exported", msg("Đã xuất bản sao lưu."), False) +
              kit.sc_if("restored", msg("Đã khôi phục bản sao lưu 22/12/2026.") +
                        kit.btn("Hoàn tác", "quiet", on="undo", icon_name="undo", cls="undo"), False) +
              "<p>Khôi phục sẽ thay toàn bộ tiến độ hiện tại.</p>" +
              '<div class="two">' + kit.btn("Xuất bản sao lưu", on="doExport", disabled="noData") + kit.btn("Khôi phục", "secondary", on="ask", cls="ask") + "</div>" +
              kit.sc_if("noData", '<p class="why">Chưa có tiến độ để xuất.</p>', False) + "</section>")
    cmp_ = ('<span class="cmp"><span></span><em>Sao lưu 22/12</em><em>Hiện tại</em>'
            '<span>Ngày đã học</span><b>3</b><b>{{ days }}</b><span>Thẻ trong bộ ôn</span><b>30</b><b>{{ deck }}</b>'
            '<span>Lần thi thử</span><b>2</b><b>{{ attempts }}</b></span>')
    dialog = kit.sc_if("dialog", kit.dialog("Thay tiến độ hiện tại?", "Khôi phục sẽ thay toàn bộ tiến độ hiện tại.",
                       cmp_ + kit.btn("Khôi phục", on="restore") + kit.btn("Hủy", "secondary", on="cancel", cls="safe")), False)
    body = ('<main class="main scroll"><h1>Cá nhân</h1>' + kit.sc_if("data", progress + skills) +
            kit.sc_if("noData", empty, False) + settings + device + backup + "</main>" + kit.nav("Profile") + dialog)
    return kit.page("S12 Cá nhân", body, ground=kit.GROUND["me"], height=844, css=CSS, script=SCRIPT, cls="profile",
                    props={k: {"editor": "boolean", "default": True} for k in ("coGiong", "coNhanDang", "coDuLieu")})
