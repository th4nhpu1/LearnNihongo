"""S16 Phòng thi (UC18). N5/N4, set "Đề 1", full exam, three single sections, history."""
import kit

STATES = {
    "": {},
    "end": {"state": {"__scrollEnd": True}},
    "n4": {"state": {"lv": "n4"}},
    "untimed": {"state": {"timed": False}},
    "no-voice": {"props": {"coGiong": False}},
    "no-voice-end": {"props": {"coGiong": False}, "state": {"__scrollEnd": True}},
}

CSS = """
.examr .main{gap:14px;padding:18px 20px 22px}
.slot{display:contents}
.hd{display:flex;justify-content:space-between;align-items:flex-end;height:116px}
.hd h1{font-size:38px;line-height:1.1;padding-bottom:22px}
.hd .cat{margin:0 4px -14px 0;position:relative;z-index:2}
.examr .seg button{color:#23304D}.examr .seg button[aria-pressed=true]{color:#fff}
.examr .seg{position:relative;z-index:3}
.notice{display:flex;gap:10px;background:#FFC93C;color:#23304D;border-radius:16px;padding:12px 14px;font-weight:600}
.notice a{display:inline-flex;align-items:center;min-height:48px;font-weight:700;text-decoration:underline;text-underline-offset:4px}
.setwrap{position:relative;margin:4px 0 0}
.setwrap::before,.setwrap::after{content:"";position:absolute;inset:8px 6px;background:#fff;border:6px solid #FFC93C;border-radius:22px;transform:rotate(2.6deg)}
.setwrap::after{transform:rotate(-2deg)}
.set.card{z-index:1;--w:10px;--r:22px;border-color:#FFC93C;padding:16px 16px 16px;align-items:stretch;text-align:left;gap:12px}
.sethead{display:flex;align-items:center;justify-content:space-between;gap:10px}
.sethead h2{font-size:30px;line-height:1.2}
.pick{display:flex;align-items:center;gap:6px;padding:4px 12px 4px 8px;border-radius:16px;background:#23304D;color:#fff;font:700 13px 'Be Vietnam Pro',sans-serif}
.time{display:flex;gap:4px;height:14px}
.time i{border-radius:7px}
.legend{display:flex;justify-content:space-between;font-size:13px;line-height:1.4}
.set .btn{margin-top:2px}
.shead{display:flex;align-items:center;justify-content:space-between;margin-top:8px;gap:12px}
.shead h2{font-size:21px}
.timer{display:flex;align-items:center;gap:10px;min-height:48px;padding:0 6px 0 16px;background:#fff;color:#23304D;border-radius:24px;font:700 15px 'Baloo 2',sans-serif;cursor:pointer}
.parts{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}
.parts .card{min-height:150px;--k:36px;justify-content:flex-end;gap:2px;padding:46px 6px 10px}
.parts b{font:800 15px/1.25 'Baloo 2',sans-serif;min-height:38px;display:flex;align-items:center;text-wrap:balance}
.parts .min{font:800 30px/1.1 'Baloo 2',sans-serif;color:var(--tx)}
.parts .u{font-size:12px}
.parts .min.no{font-size:19px;line-height:1.3;min-height:52px;display:flex;align-items:center;justify-content:center}
.parts .off.card{background:#D9DEE8;--edge:#8D97AE}
.parts .off .min{font-size:15px;color:#23304D;line-height:1.3;min-height:48px;display:flex;align-items:center}
.hist{background:#fff;color:#23304D;border-radius:18px;padding:2px 14px}
.h{display:flex;align-items:center;gap:10px;min-height:64px;padding:8px 0;border-bottom:2px solid #E2E5F4}
.h:last-child{border-bottom:0}
.h .col{flex:1;display:flex;flex-direction:column}
.h b{font:800 17px/1.3 'Baloo 2',sans-serif}
.h .r{text-align:right;display:flex;flex-direction:column}
.empty{border:3px dashed #AEB6E8;border-radius:18px;padding:22px 16px;text-align:center}
.foot{font-size:13px;color:#DCE0F8}
"""

SCRIPT = r"""
state = { lv: 'n5', timed: true };
// switching level keeps the reading position
level(lv) {
  const main = document.querySelector('.examr .main'), top = main ? main.scrollTop : 0;
  this.setState({ lv }, () => { if (main) main.scrollTop = top; });
}
renderVals() {
  const n5 = this.state.lv === 'n5';
  const voice = this.props.coGiong ?? true;
  const m = n5 ? [20, 40, 30] : [25, 55, 35];
  return {
    isN5: n5, isN4: !n5, level: n5 ? 'N5' : 'N4',
    onN5: n5, onN4: !n5,
    toN5: () => this.level('n5'), toN4: () => this.level('n4'),
    t1: m[0], t2: m[1], t3: m[2], tAll: m[0] + m[1] + (voice ? m[2] : 0),
    sections: voice ? 'ba phần' : 'hai phần',
    voice, noVoice: !voice,
    taken: n5 ? 'Đã làm, lần này tính là làm lại' : 'Chưa làm',
    timed: this.state.timed,
    togTimed: () => this.setState({ timed: !this.state.timed }),
    timedOn: this.state.timed, timedOff: !this.state.timed
  };
}
"""


def _part(skill, name, hole):
    mins = (kit.sc_if("timedOn", f'<span class="min">{{{{ {hole} }}}}</span><span class="u">phút</span>') +
            kit.sc_if("timedOff", '<span class="min no">Không<br>tính giờ</span><span class="u">&#160;</span>', False))
    return f'<a class="card small sk-{skill}" href="ExamQuestion.dc.html">{kit.kana(skill)}<b>{name}</b>{mins}</a>'


def _slot(html):
    """Keeps the siblings in place when a condition flips, so the page is not rebuilt around the learner."""
    return f'<div class="slot">{html}</div>'


def build():
    head = '<div class="hd"><h1>Phòng thi</h1>' + kit.cat("headband", 112) + "</div>"
    seg = kit.segmented([("N5", "{{ onN5 }}", "toN5"), ("N4", "{{ onN4 }}", "toN4")], "Cấp độ")
    n4 = kit.sc_if("isN4", '<p class="notice" role="status">' + kit.icon("warn", 24, 2.4) +
                   '<span>Bài học hiện chỉ đến N5. Đề N4 có nội dung chưa học.</span></p>', False)
    novoice = kit.sc_if("noVoice", '<div class="notice" role="status">' + kit.icon("warn", 24, 2.4) +
                        '<span>Chưa có giọng đọc tiếng Nhật. Bài thi toàn bộ sẽ bỏ phần Nghe, không ước tính đạt hay không.<br>'
                        '<a href="Profile.dc.html">Mở cài đặt</a></span></div>', False)
    bar = ('<div class="time" aria-hidden="true"><i style="flex: {{ t1 }};background:#1FA36B"></i>'
           '<i style="flex: {{ t2 }};background:#2B6FE0"></i>' +
           kit.sc_if("voice", '<i style="flex: {{ t3 }};background:#E57A00"></i>') + "</div>")
    full = ('<div class="setwrap"><section class="card set"><div class="sethead"><h2>Đề 1</h2>'
            f'<span class="pick">{kit.icon("check", 18, 3.2)}Đang chọn</span></div>'
            '<p class="small">{{ level }}, {{ sections }} liên tiếp. {{ taken }}.</p>' + bar +
            '<div class="legend"><span>Tổng cộng {{ tAll }} phút, luôn tính giờ</span></div>' +
            kit.btn("Thi toàn bài {{ level }}", href="ExamQuestion.dc.html") + "</section></div>")
    timer = ('<label class="timer"><span>Tính giờ</span><input type="checkbox" class="sw" role="switch" '
             'checked="{{ timed }}" onChange="{{ togTimed }}"></label>')
    listening = (kit.sc_if("voice", _part("listening", "Nghe", "t3")) +
                 kit.sc_if("noVoice", '<div class="off card small sk-listening">' + kit.kana("listening") +
                           '<b>Nghe</b><span class="min">Đang khóa</span><span class="u">&#160;</span></div>', False))
    parts = ('<div class="shead"><h2>Thi từng phần</h2>' + timer + '</div><div class="parts">' +
             _part("vocab", "Từ vựng và kanji", "t1") + _part("grammar", "Ngữ pháp và đọc", "t2") + listening + "</div>")
    h = lambda title, date, val, note, href=None: (
        f'<{"a" if href else "div"} class="h"' + (f' href="{href}"' if href else "") +
        f'><span class="col"><b>{title}</b><span class="small muted">{date}</span></span>'
        f'<span class="r"><b>{val}</b><span class="small muted">{note}</span></span>' +
        (kit.icon("next", 22, 2.6) if href else '<span style="width:22px"></span>') + f'</{"a" if href else "div"}>')
    hist = ('<div class="shead"><h2>Bài thi thử đã làm</h2></div>' +
            kit.sc_if("isN5", '<div class="hist">' +
                      h("N5, toàn bài", "29/12/2026", "120/180", "ước tính", "ExamResult.dc.html") +
                      h("Từ vựng và kanji", "22/12/2026", "12/20", "câu đúng") +
                      h("Nghe", "15/12/2026", "5/10", "câu đúng") + "</div>") +
            kit.sc_if("isN4", '<p class="empty">Chưa có bài thi thử N4 nào.</p>', False))
    foot = '<p class="foot">Câu hỏi tự soạn theo kiểu JLPT. Kết quả là ước tính.</p>'
    body = '<main class="main scroll">' + head + seg + _slot(n4) + _slot(novoice) + full + parts + _slot(hist) + foot + "</main>" + kit.nav("ExamRoom")
    return kit.page("S16 Phòng thi", body, ground=kit.GROUND["exam"], height=844, css=CSS, script=SCRIPT, cls="examr dark",
                    props={"coGiong": {"editor": "boolean", "default": True}})
