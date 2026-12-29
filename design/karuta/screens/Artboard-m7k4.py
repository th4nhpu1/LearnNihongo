"""S01 Chuẩn bị (UC01). The cat looks over the device check; two start cards; restore."""
import kit

STATES = {
    "": {},
    "all-ok": {"props": {"goiNoi": True}},
    "no-voice": {"props": {"coGiong": False, "goiNoi": True}},
    "none": {"props": {"coGiong": False, "goiNoi": False}},
    "kana": {"state": {"start": "kana"}},
    "opened": {"state": {"asked": "noi"}},
    "testing": {"state": {"testing": True}},
}

CSS = """
.setup .main{padding:16px 20px 8px;gap:0}
.hi{position:relative;z-index:2;display:flex;align-items:flex-end;justify-content:space-between;gap:8px}
.hi h1{padding-bottom:52px}
.hi .cat{margin-right:6px;margin-bottom:-27px}
.hi .sub{position:absolute;left:0;bottom:6px;max-width:156px;font-size:13px;line-height:1.45}
.checks{background:#fff;border-radius:22px;padding:6px 16px;box-shadow:0 8px 18px -8px rgba(35,48,77,.45)}
.chk{display:grid;grid-template-columns:44px minmax(0,1fr);column-gap:12px;padding:10px 0}
.chk+.chk{border-top:2px dashed #C3CADB}
.chk .badge{width:44px;height:44px;border-radius:22px;display:grid;place-items:center;color:#fff;background:#12663F}
.chk.miss .badge{background:#FFC93C;color:#23304D;border:3px solid #23304D}
.chk h2{font-size:17px}
.chk .status{font:700 14px/1.4 'Be Vietnam Pro',sans-serif;color:#12663F}
.chk.miss .status{color:#23304D}
.chk p{grid-column:2;font-size:13px;line-height:1.45;margin-top:4px;color:#3F4C6B}
.chk .act{grid-column:2;justify-self:start;margin-top:8px;display:flex;align-items:center;gap:10px}
.mini{flex:none;white-space:nowrap;display:flex;align-items:center;gap:8px;min-height:48px;padding:0 18px;border:3px solid #23304D;border-radius:24px;background:#fff;font:800 16px 'Baloo 2',sans-serif;cursor:pointer}
.mini:active{transform:scale(.97)}
.said{font-size:12px;line-height:1.35;color:#3F4C6B}
.bars{display:flex;align-items:center;gap:3px;height:24px}
.bars i{width:5px;border-radius:3px;background:#12663F;height:10px;animation:bar .7s ease-in-out infinite alternate}
.bars i:nth-child(2){height:22px;animation-delay:.15s}.bars i:nth-child(3){height:15px;animation-delay:.3s}.bars i:nth-child(4){height:19px;animation-delay:.45s}
@keyframes bar{from{transform:scaleY(.4)}to{transform:scaleY(1)}}
.free{font:700 14px/1.4 'Be Vietnam Pro',sans-serif;text-align:center;margin-top:10px}
.pick{flex:1 0 auto;display:flex;flex-direction:column;gap:8px;margin:12px -20px 0;padding:0 20px}
.starts{flex:1;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;max-height:200px;margin:0 -8px;padding:0 8px}
.start{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;min-height:124px;padding:8px 6px;background:#fff;border:5px solid #fff;border-radius:18px;cursor:pointer;text-align:center;box-shadow:0 8px 18px -8px rgba(35,48,77,.45);transition:transform .25s cubic-bezier(.16,1,.3,1)}
.start b{font:600 40px/1.35 'Klee One',serif}
.start strong{font:800 18px/1.2 'Baloo 2',sans-serif}
.start span{font-size:12px;line-height:1.35;color:#3F4C6B}
.start.on{border-color:#23304D;transform:rotate(-2deg) translateY(-2px)}
.start .tick{position:absolute;top:6px;right:6px;width:28px;height:28px;border-radius:14px;background:#23304D;color:#fff;display:none;place-items:center}
.start.on .tick{display:grid}
.restore{margin-top:auto;padding-top:4px;display:flex;flex-direction:column}
"""

SCRIPT = r"""
state = { start: 'l1', testing: false, asked: '' };
renderVals() {
  const s = this.state;
  const voice = this.props.coGiong !== false;
  const pack = this.props.goiNoi === true;
  return {
    voice, noVoice: !voice, pack, noPack: !pack, anyMiss: !voice || !pack,
    voiceCls: voice ? '' : 'miss', packCls: pack ? '' : 'miss',
    askedVoice: s.asked === 'giong', askedPack: s.asked === 'noi',
    openVoice: () => this.setState({ asked: 'giong' }), openPack: () => this.setState({ asked: 'noi' }),
    testing: s.testing,
    test: () => { this.setState({ testing: true }); setTimeout(() => this.setState({ testing: false }), 2400); },
    l1: s.start === 'l1', kana: s.start === 'kana',
    l1Cls: s.start === 'l1' ? 'on' : '', kanaCls: s.start === 'kana' ? 'on' : '',
    pickL1: () => this.setState({ start: 'l1' }), pickKana: () => this.setState({ start: 'kana' })
  };
}
"""


def _check(title, ok, miss, ok_text, miss_text, open_hole, asked, extra=""):
    badge = lambda i: f'<span class="badge" aria-hidden="true">{kit.icon(i, 24, 3)}</span>'
    mini = lambda label, on: f'<button type="button" class="mini" onClick="{{{{ {on} }}}}">{label}</button>'
    good = (badge("check") + f'<div><h2>{title}</h2><span class="status">Đã có trên máy</span></div>'
            f'<p>{ok_text}</p>{extra}')
    bad = (badge("warn") + f'<div><h2>{title}</h2><span class="status">Chưa cài</span></div>'
           f'<p>{miss_text}</p><div class="act">{mini("Mở cài đặt", open_hole)}' +
           kit.sc_if(asked, '<span class="said" role="status">Cài xong thì quay lại đây.</span>', False) + "</div>")
    return kit.sc_if(ok, f'<div class="chk">{good}</div>', ok == "voice") + kit.sc_if(miss, f'<div class="chk miss">{bad}</div>', miss != "noVoice")


def _start(cls, on, pick, big, title, sub):
    return (f'<button type="button" class="start {{{{ {cls} }}}}" aria-pressed="{{{{ {on} }}}}" onClick="{{{{ {pick} }}}}">'
            f'<span class="tick" aria-hidden="true">{kit.icon("check", 18, 3.4)}</span>'
            f'<b lang="ja">{big}</b><strong>{title}</strong><span>{sub}</span></button>')


def build():
    listen = ('<div class="act"><button type="button" class="mini" onClick="{{ test }}">' + kit.icon("sound", 20) + "Nghe thử</button>" +
              kit.sc_if("testing", '<span class="bars" aria-hidden="true"><i></i><i></i><i></i><i></i></span>'
                        '<span class="said" role="status">Đang phát</span>', False) + "</div>")
    checks = ('<section class="checks" aria-label="Kiểm tra máy">' +
              _check("Giọng đọc", "voice", "noVoice", "Dùng để đọc mẫu tiếng Nhật.",
                     "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.", "openVoice", "askedVoice", listen) +
              _check("Nhận dạng giọng nói", "pack", "noPack", "Dùng khi luyện nói, chạy ngoại tuyến.",
                     "Chưa có gói nhận dạng tiếng Nhật. Vẫn ghi âm và nghe lại được.", "openPack", "askedPack") +
              "</section>")
    body = ('<main class="main scroll"><div class="hi"><h1 class="display">Chuẩn bị</h1>'
            '<p class="sub">Học ngoại tuyến, không cần tài khoản.</p>' + kit.cat("peek", 164) + "</div>" + checks +
            kit.sc_if("anyMiss", '<p class="free">Thiếu mục nào cũng vẫn vào học được.</p>') +
            '<div class="pick" role="group" aria-labelledby="startl"><h2 id="startl">Bắt đầu từ đâu</h2><div class="starts">' +
            _start("l1Cls", "l1", "pickL1", "学生", "Bài 1", "Giới thiệu bản thân") +
            _start("kanaCls", "kana", "pickKana", "あア", "Kana", "Hiragana và katakana") +
            '</div></div><div class="restore">' +
            kit.btn("Khôi phục từ bản sao lưu", "quiet", href="Profile.dc.html") + "</div></main>" +
            kit.footer(kit.sc_if("l1", kit.btn("Vào bài 1", href="Main.dc.html")) +
                       kit.sc_if("kana", kit.btn("Ôn kana trước", href="Main.dc.html"), False)))
    boolean = lambda d: {"editor": "boolean", "default": d}
    return kit.page("S01 Chuẩn bị", body, ground=kit.YELLOW, height=844, css=CSS, script=SCRIPT, cls="setup",
                    props={"coGiong": boolean(True), "goiNoi": boolean(False)})
