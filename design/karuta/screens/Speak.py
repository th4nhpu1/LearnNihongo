"""S08 Nói (UC06, UC07). A large pink card carries the phrase; a big mic with idle, listening and
result states; record and compare with self rating. Recording and recognition are simulated."""
import kit

STATES = {
    "": {},
    "furigana": {"state": {"open": {"1": True, "2": True}}},
    "playing": {"state": {"playing": "slow"}},
    "listening": {"state": {"mic": "listening"}},
    "result": {"state": {"mic": "result"}},
    "recording": {"state": {"mic": "result", "rec": "on"}},
    "recorded": {"state": {"mic": "result", "rec": "done", "heard": "mine", "self": "ok"}},
    "no-pack": {"props": {"coGoi": False}},
    "no-pack-recorded": {"props": {"coGoi": False}, "state": {"rec": "done"}},
    "recorded-end": {"state": {"mic": "result", "rec": "done", "heard": "mine", "self": "ok", "__scrollEnd": True}},
}

CSS = """
.speak .topbar{padding-top:10px}
.speak .topbar .pips i{width:26px}
.speak .main{padding:6px 20px 12px;gap:8px}
.speak .compare{gap:8px}
.speak h1{font-size:24px}
.phrase.card.hero{--k:46px;padding:14px 12px 14px;justify-content:flex-start}
.phrase h1{align-self:flex-start;text-align:left;padding-right:52px;font-size:22px;line-height:1.3;min-height:38px}
.phrase .jp.hv{margin-top:2px;line-height:2.55}
.phrase .jp.hv+.jp.hv{margin-top:0;line-height:2.75}
.phrase .jp.hv .k{height:72px;line-height:52px}
.phrase .jp.hv .ch{line-height:52px}
.phrase .jp.hv .h{top:53px;font-size:12px;line-height:16px}
.phrase .jp.hv .ch{margin:0 3px}
.phrase .jp.hv.plain{line-height:1.5;margin-top:0}
.result .head{display:flex;align-items:center;justify-content:space-between;gap:8px}
.phrase .vi{font-size:15px;line-height:1.45;margin-top:6px}
.ears{display:flex;gap:10px;align-self:stretch;margin-top:8px}
.ears button{flex:1;display:flex;align-items:center;justify-content:center;gap:8px;min-height:52px;border:0;border-radius:26px;background:#FCE6F0;color:#23304D;font:800 16px 'Baloo 2',sans-serif;cursor:pointer}
.ears button[aria-pressed=true]{background:#A81F5D;color:#fff}
.ears button:active{transform:scale(.97)}
.playnote{font-size:12px;line-height:18px;min-height:18px;color:#3F4C6B;margin-top:4px;margin-bottom:-8px}
.stage{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px}
.microw{display:flex;align-items:center;justify-content:center;gap:14px;height:124px}
.mic{position:relative;width:112px;height:112px;flex:none;border-radius:56px;border:6px solid #fff;background:#C4311C;color:#fff;display:grid;place-items:center;padding:0;cursor:pointer;box-shadow:0 10px 20px -8px rgba(35,48,77,.55);transition:transform .15s cubic-bezier(.16,1,.3,1)}
.mic:active{transform:scale(.95)}
.mic.live{background:#23304D;border-color:#D93A7C}
.wave{display:flex;align-items:center;gap:5px;width:54px;height:72px;justify-content:center}
.wave i{width:6px;border-radius:3px;background:#A81F5D;animation:bar .5s ease-in-out infinite alternate}
.wave i:nth-child(1){height:24px}.wave i:nth-child(2){height:52px;animation-delay:.12s}.wave i:nth-child(3){height:38px;animation-delay:.28s}.wave i:nth-child(4){height:66px;animation-delay:.2s}
@keyframes bar{from{transform:scaleY(.35)}to{transform:scaleY(1)}}
.cue{font:800 18px/1.3 'Baloo 2',sans-serif;text-align:center}
.sim{font-size:12px;line-height:1.4;text-align:center;color:#3F4C6B}
.result{background:#fff;border-radius:22px;padding:10px 10px 8px;display:flex;flex-direction:column;gap:8px;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.result h2{font-size:20px;padding-left:4px}
.chips{display:flex;flex-wrap:wrap;gap:6px;margin:0;padding:0;list-style:none}
.chips li{display:flex;align-items:center;gap:4px;min-height:36px;padding:2px 7px;border-radius:12px;background:#E2F6EC;border:2px solid #12663F;font:600 17px/1.2 'Klee One',serif}
.chips li svg{color:#12663F}
.chips li.miss{background:#fff;border:3px dashed #AE2D19;color:#AE2D19}
.chips li.miss svg{color:#AE2D19}
.chips li.miss small{font:700 12px/1.3 'Be Vietnam Pro',sans-serif}
.again{display:flex;align-items:center;justify-content:center;gap:8px;min-height:48px;padding:0 14px;border:3px solid #23304D;border-radius:26px;background:#fff;font:800 17px 'Baloo 2',sans-serif;cursor:pointer}
.compare{display:flex;flex-direction:column;gap:10px}
.compare h2{font-size:18px}
.trio{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}
.trio button{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;min-height:76px;padding:6px 2px;border:3px solid #D93A7C;border-radius:18px;background:#fff;font:700 13px/1.25 'Be Vietnam Pro',sans-serif;cursor:pointer}
.trio button[aria-pressed=true]{background:#A81F5D;border-color:#A81F5D;color:#fff}
.trio button:disabled{border-style:dashed;border-color:#6B7690;color:#3F4C6B;background:transparent;cursor:default}
.rate{display:flex;flex-direction:column;gap:6px}
.rate .seg button{display:flex;align-items:center;justify-content:center;gap:6px}
.rate .seg button[aria-pressed=false] svg{visibility:hidden}
.pitch{font-size:13px;line-height:1.45;text-align:center}
.missing{background:#fff;border-radius:18px;padding:10px 12px;display:flex;align-items:center;gap:10px}
.missing p{flex:1;font-size:13px;line-height:1.45}
.missing .again{flex:none;font-size:15px}
.duo{grid-template-columns:repeat(2,minmax(0,1fr))}
.solo .microw{height:96px}
.solo .mic{width:96px;height:96px;border-radius:48px}
.duo button{min-height:64px}
"""

SCRIPT = r"""
state = { open: {}, playing: '', mic: 'idle', rec: '', heard: '', self: '', asked: false };
play(kind) {
  this.setState({ playing: kind });
  clearTimeout(this.pt);
  this.pt = setTimeout(() => this.setState({ playing: '' }), 2200);
}
listen() {
  clearTimeout(this.mt);
  if (this.state.mic === 'listening') { this.setState({ mic: 'result' }); return; }
  this.setState({ mic: 'listening', playing: '' });
  this.mt = setTimeout(() => this.setState({ mic: 'result' }), 4000);
}
toggleRec() {
  const stop = this.state.rec === 'on';
  this.setState({ rec: stop ? 'done' : 'on', heard: '', self: '' });
  // the self rating appears below the fold
  if (stop) setTimeout(() => { const m = document.querySelector('.speak .main'); if (m) m.scrollTo({ top: m.scrollHeight, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' }); }, 60);
}
renderVals() {
  const s = this.state;
  const pack = this.props.coGoi !== false;
  // moving on is the main action only once there is a result or a finished recording, and nothing is recording
  const ready = ((pack && s.mic === 'result') || s.rec === 'done') && s.rec !== 'on';
  const out = {
    pack, noPack: !pack,
    normal: s.playing === 'normal', slow: s.playing === 'slow',
    playNote: s.playing ? 'Đang phát ' + (s.playing === 'slow' ? 'chậm' : 'câu mẫu') : '',
    hear: () => this.play('normal'), hearSlow: () => this.play('slow'),
    idle: pack && s.mic === 'idle', listening: pack && s.mic === 'listening', result: pack && s.mic === 'result',
    next: ready,
    skip: !ready,
    cue: s.rec === 'on' ? 'Đang ghi. Bấm để dừng.' : s.rec === 'done' ? 'Bấm để ghi lại' : 'Bấm để ghi âm',
    micLabel: s.rec === 'on' ? 'Dừng ghi' : s.rec === 'done' ? 'Ghi lại' : 'Ghi âm',
    liveCls: s.rec === 'on' ? 'live' : '',
    mic: () => this.listen(),
    recOn: s.rec === 'on', recorded: s.rec === 'done', noRec: s.rec !== 'done',
    recLabel: s.rec === 'on' ? 'Dừng ghi' : s.rec === 'done' ? 'Ghi lại' : 'Ghi âm',
    recNote: s.rec === 'on' ? 'Đang ghi, tối đa 15 giây' : s.rec === 'done' ? 'Đã ghi âm. Nghe hai bản để so sánh.' : 'Ghi âm rồi nghe hai bản để so sánh.',
    notOn: s.rec !== 'on',
    record: () => this.toggleRec(),
    heardModel: s.heard === 'model', heardMine: s.heard === 'mine',
    model: () => this.setState({ heard: 'model' }), mine: () => this.setState({ heard: 'mine' }),
    isOk: s.self === 'ok', isMore: s.self === 'more',
    ok: () => this.setState({ self: 'ok' }), more: () => this.setState({ self: 'more' }),
    asked: s.asked, ask: () => this.setState({ asked: true })
  };
""" + "%JA%" + r"""
  return out;
}
"""


def build():
    ja = kit.Ja(hv_size=12)  # matches .phrase .jp.hv .h in CSS
    pips = ('<span class="pips sk-speaking" role="img" aria-label="Câu 2 trên 5">' +
            '<i class="on"></i>' * 2 + "<i></i>" * 3 + "</span>")
    jp = ja.jp(["はじめまして。"], hv=True, size=28, cls="plain") + ja.jp([("わたし", [("私", "TƯ")]), "は", ("がくせい", [("学", "HỌC"), ("生", "SINH")]), "です。"], hv=True, size=28)
    ear = lambda label, ic, on, pressed: (f'<button type="button" aria-pressed="{{{{ {pressed} }}}}" onClick="{{{{ {on} }}}}">{kit.icon(ic, 22, 2.2)}{label}</button>')
    card = kit.card("hero", "speaking", '<h1>Nghe rồi nói theo</h1>' + jp +
                    '<p class="vi">Rất vui được gặp bạn. Tôi là sinh viên.</p>'
                    '<div class="ears">' + ear("Nghe", "sound", "hear", "normal") + ear("Nghe chậm", "slow", "hearSlow", "slow") + "</div>"
                    '<p class="playnote" role="status">{{ playNote }}</p>', cls="phrase")
    wave = '<span class="wave" aria-hidden="true"><i></i><i></i><i></i><i></i></span>'
    gap = '<span class="wave" aria-hidden="true"></span>'
    idle = kit.sc_if("idle", '<div class="stage"><div class="microw"><button type="button" class="mic" onClick="{{ mic }}" aria-label="Bấm để nói">' +
                     kit.icon("mic", 46, 2.2) + '</button></div><p class="cue">Bấm để nói</p>'
                     '<p class="sim">Chỉ so từ nhận ra được, không chấm cao độ.</p></div>')
    listening = kit.sc_if("listening", '<div class="stage"><div class="microw">' + wave +
                          '<button type="button" class="mic live" onClick="{{ mic }}" aria-label="Dừng nghe">' + kit.icon("stop", 40, 2.4) + "</button>" + wave +
                          '</div><p class="cue" role="status">Đang nghe. Bấm để dừng.</p><p class="sim">Chỉ so từ nhận ra được, không chấm cao độ.</p></div>', False)
    chip = lambda w: f"<li>{kit.icon('check', 18, 3.2)}<span lang='ja'>{w}</span></li>"
    result = kit.sc_if("result", '<section class="result" role="status"><div class="head"><h2>Nhận ra 4/5 từ</h2>'
                       '<button type="button" class="again" onClick="{{ mic }}">' + kit.icon("mic", 22, 2.2) + 'Nói lại</button></div><ul class="chips">' +
                       "".join(chip(w) for w in ["はじめまして", "私", "は", "学生"]) +
                       f'<li class="miss">{kit.icon("cross", 18, 3.2)}<span lang="ja">です</span><small>chưa nhận ra</small></li></ul>'
                       '<p class="sim">Chỉ so từ nhận ra được, không chấm cao độ.</p></section>', False)
    missing = kit.sc_if("noPack", '<section class="missing"><p>Chưa có gói nhận dạng tiếng Nhật. Vẫn ghi âm và nghe lại được.'
                        + kit.sc_if("asked", ' <span role="status">Cài xong thì quay lại đây.</span>', False) +
                        '</p><button type="button" class="again" onClick="{{ ask }}">Mở cài đặt</button></section>', False)
    others = ('<button type="button" onClick="{{ model }}" aria-pressed="{{ heardModel }}">' + kit.icon("sound", 26) + "<span>Câu mẫu</span></button>"
              '<button type="button" onClick="{{ mine }}" aria-pressed="{{ heardMine }}" disabled="{{ noRec }}">' + kit.icon("play", 26) + "<span>Bản của bạn</span></button></div>")
    trio = ('<div class="trio">'
            '<button type="button" onClick="{{ record }}" aria-pressed="{{ recOn }}">' +
            kit.sc_if("notOn", kit.icon("mic", 26)) + kit.sc_if("recOn", kit.icon("stop", 26), False) + "<span>{{ recLabel }}</span></button>" + others)
    # without the speech pack, recording is the main activity: it takes the big microphone
    solo = ('<div class="stage solo"><div class="microw"><button type="button" class="mic {{ liveCls }}" onClick="{{ record }}" aria-label="{{ micLabel }}">' +
            kit.sc_if("notOn", kit.icon("mic", 46, 2.2)) + kit.sc_if("recOn", kit.icon("stop", 40, 2.4), False) +
            '</button></div><p class="cue">{{ cue }}</p></div>')
    rate = kit.sc_if("recorded", '<div class="rate land">' + kit.segmented(
        [(kit.icon("check", 18, 3.2) + "Ổn", "{{ isOk }}", "ok"), (kit.icon("check", 18, 3.2) + "Cần luyện thêm", "{{ isMore }}", "more")],
        "Bạn tự đánh giá") + "</div>", False)
    head = '<h2>Ghi âm và so sánh</h2>'
    note = '<p class="sim" role="status">{{ recNote }}</p>'
    compare = (kit.sc_if("pack", '<section class="compare">' + head + trio + note + rate + "</section>") +
               kit.sc_if("noPack", '<section class="compare">' + head + solo + '<div class="trio duo">' + others + note + rate + "</section>", False))
    nxt = (kit.sc_if("next", kit.btn("Tiếp tục", href="Lesson1.dc.html"), False) +
           kit.sc_if("skip", kit.btn("Tiếp tục", "secondary", href="Lesson1.dc.html")))
    body = (kit.topbar(pips, "2/5", close="Lesson1.dc.html") + '<main class="main scroll">' +
            card + idle + listening + result + compare + missing + "</main>" + kit.footer(nxt))
    return kit.page("S08 Nói", body, ground=kit.SKILLS["speaking"][3], height=844, css=CSS, cls="speak",
                    script=SCRIPT.replace("%JA%", ja.js()), props={"coGoi": {"editor": "boolean", "default": True}})
