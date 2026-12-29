"""S14 Nghe (UC17). Cat with headphones, a big play button, the question, then the transcript as
two speakers' speech cards. Playback is simulated: nothing here produces sound."""
import kit

STATES = {
    "": {},
    "playing": {"state": {"line": 1}},
    "slow": {"state": {"line": 2, "speed": "slow"}},
    "picked": {"state": {"ans": 0}},
    "right": {"state": {"ans": 0, "done": True}},
    "wrong": {"state": {"ans": 1, "done": True, "open": {"1": True}}},
    "replay-line": {"state": {"ans": 0, "done": True, "one": 4, "__scrollEnd": True}},
    "no-voice": {"props": {"coGiong": False}},
    "right-end": {"state": {"ans": 0, "done": True, "__scrollEnd": True}},
    "wrong-end": {"state": {"ans": 1, "done": True, "__scrollEnd": True}},
}

CSS = """
.listen .topbar{padding-top:10px}
.listen .main{padding:8px 20px 10px;gap:10px}
.listen h1{font-size:24px}
.intro{display:flex;flex-direction:column;gap:2px}
.intro p{font-size:14px}
.player{position:relative;background:#fff;border:8px solid #E57A00;border-radius:22px;padding:12px 14px 14px;display:flex;flex-direction:column;gap:10px;box-shadow:0 8px 18px -8px rgba(35,48,77,.45)}
.player>.kana{--k:40px;background:#C76A00}
.catbox{display:flex;justify-content:center;margin-bottom:-6px}
.player.compact{display:grid;grid-template-columns:minmax(0,1fr) 48px 32px;column-gap:8px;row-gap:8px;padding:8px 10px 10px}
.compact .deck{gap:10px}
.compact .play{width:60px;height:60px;border-radius:30px}
.compact .now{gap:0;padding:0}
.compact .now b{font-size:17px}
.compact .wave{height:22px}
.compact .wave.on i{max-height:22px}
.compact .replay{grid-column:2;grid-row:1;align-self:end;width:48px;height:48px;padding:0;margin-bottom:6px}
.compact .replay span{display:none}
.compact .seg{grid-column:1/-1}
.compact>.kana{--k:30px;top:19px;right:10px}
.deck{display:flex;align-items:center;gap:14px}
.play{width:88px;height:88px;flex:none;border-radius:44px;border:0;background:#8A4700;color:#fff;display:grid;place-items:center;cursor:pointer;padding:0;box-shadow:0 8px 16px -8px rgba(35,48,77,.6);transition:transform .15s cubic-bezier(.16,1,.3,1)}
.play:active{transform:scale(.95)}
.play:disabled{background:#D9DEE8;color:#3F4C6B;box-shadow:none;cursor:default}
.now{flex:1;min-width:0;display:flex;flex-direction:column;gap:4px;padding-right:28px}
.now b{font:800 19px/1.25 'Baloo 2',sans-serif}
.now .sub{font-size:12px;line-height:1.4;color:#3F4C6B}
.wave{display:flex;align-items:center;gap:4px;height:36px}
.wave i{width:6px;border-radius:3px;background:#8A4700;height:6px}
.wave.on i{animation:bar .5s ease-in-out infinite alternate}
.wave.on i:nth-child(1){height:16px}.wave.on i:nth-child(2){height:34px;animation-delay:.12s}.wave.on i:nth-child(3){height:24px;animation-delay:.28s}.wave.on i:nth-child(4){height:36px;animation-delay:.2s}.wave.on i:nth-child(5){height:20px;animation-delay:.05s}.wave.on i:nth-child(6){height:30px;animation-delay:.33s}
@keyframes bar{from{transform:scaleY(.35)}to{transform:scaleY(1)}}
.player .seg{background:#FFEFD6}
.replay{display:flex;align-items:center;justify-content:center;gap:8px;min-height:48px;border:3px solid #23304D;border-radius:24px;background:#fff;font:800 16px 'Baloo 2',sans-serif;cursor:pointer}
.replay:disabled{border-color:#6B7690;color:#3F4C6B;cursor:default}
.quiz{display:flex;flex-direction:column;gap:8px}
.quiz h2,.script h2{font-size:21px}
.quiz .choice{min-height:52px}
.quiz .choice .col .state{display:block;font-size:13px}
.quiz .choice .col .state:empty{display:none}
.quiz .choice.is-wrong .state{color:#AE2D19}.quiz .choice.is-correct .state{color:#12663F}
.fb{display:flex;gap:10px;align-items:flex-start;padding:10px 12px;border-radius:14px;background:#fff;border:3px solid #12663F;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.fb.no{border-color:#AE2D19}
.fb>svg{color:#12663F;margin-top:2px}.fb.no>svg{color:#AE2D19}
.fb b{font:800 18px/1.3 'Baloo 2',sans-serif;display:block}
.fb p{font-size:13px;line-height:1.5}
.later{font-size:13px;text-align:center}
.script{display:flex;flex-direction:column;gap:10px}
.say{position:relative;align-self:flex-start;width:318px;background:#fff;border:5px solid #23304D;border-radius:18px 18px 18px 4px;padding:6px 10px 8px}
.say.r{align-self:flex-end;border-color:#E57A00;border-radius:18px 18px 4px 18px}
.say.now-on{background:#FFDDAA}
.say.key{border-style:dashed;border-color:#12663F}
.who{display:flex;align-items:center;gap:8px}
.who b{font:800 15px 'Baloo 2',sans-serif;flex:1}
.who .icbtn{background:#FFEFD6;box-shadow:none}
.who .icbtn[aria-pressed=true]{background:#8A4700;color:#fff}
.say .jp.hv{font-size:21px;line-height:48px}
.who .icbtn{margin-bottom:-6px}
.fb .ja{display:block;font-size:15px}
.say .jp.hv .k{height:48px}
.say .jp.hv{--hv-below:14px}
.say .jp.hv .h{top:44px;font-size:11px;line-height:14px}
.say .vi{font-size:13px;line-height:1.45}
.keytag{display:flex;align-items:center;gap:4px;font:700 12px/1.6 'Be Vietnam Pro',sans-serif;color:#12663F;margin-top:2px}
.novoice{margin:auto 0;position:relative;background:#fff;border:8px solid #E57A00;border-radius:22px;padding:40px 20px 28px;display:flex;flex-direction:column;gap:14px;align-items:center;justify-content:center;text-align:center;box-shadow:0 8px 18px -8px rgba(35,48,77,.45)}
.novoice>.kana{--k:40px;background:#C76A00}
.novoice h2{font-size:21px}
.novoice .badge{width:72px;height:72px;border-radius:36px;display:grid;place-items:center;background:#FFC93C;color:#23304D;border:3px solid #23304D}
.quiz .btn.quiet{align-self:center}
"""

SCRIPT = r"""
state = { open: {}, speed: 'norm', line: 0, one: 0, ans: -1, done: false, asked: false };
SPEAKERS = ['Tanaka', 'Linh', 'Tanaka', 'Linh'];
stop() { clearTimeout(this.pt); }
run(n) {
  this.stop();
  this.setState({ line: n, one: 0 });
  this.pt = setTimeout(() => { if (n < 4) this.run(n + 1); else this.setState({ line: 0 }); }, this.state.speed === 'slow' ? 2400 : 1500);
}
toTop() { setTimeout(() => { const m = document.querySelector('.listen .main'); if (m) m.scrollTo({ top: 0, behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' }); }, 60); }
one(n) {
  this.stop();
  this.setState({ one: n, line: 0 });
  this.pt = setTimeout(() => this.setState({ one: 0 }), 1800);
}
renderVals() {
  const s = this.state;
  const voice = this.props.coGiong !== false;
  const out = {
    voice, noVoice: !voice, silent: !voice,
    playing: s.line > 0, stopped: !s.line,
    waveCls: s.line ? 'on' : '',
    nowTitle: !voice ? 'Chưa nghe được' : s.line ? this.SPEAKERS[s.line - 1] + ' đang nói' : 'Hội thoại 4 câu',
    nowSub: s.line ? 'Câu ' + s.line + '/4' : s.done ? 'Nghe lại để đối chiếu.' : 'Có thể nghe nhiều lần.',
    playerCls: s.done ? 'compact' : '',
    playLabel: s.line ? 'Dừng' : 'Nghe',
    toggle: () => { if (s.line) { this.stop(); this.setState({ line: 0 }); } else this.run(1); },
    replay: () => this.run(1),
    isNorm: s.speed === 'norm', isSlow: s.speed === 'slow',
    norm: () => this.setState({ speed: 'norm' }), slow: () => this.setState({ speed: 'slow' }),
    asked: s.asked, ask: () => this.setState({ asked: true })
  };
  for (let n = 1; n <= 4; n++) {
    out['on' + n] = s.one === n;
    out['cls' + n] = s.one === n || s.line === n ? 'now-on' : '';
    out['r' + n] = () => this.one(n);
  }
  for (let i = 0; i < 3; i++) {
    const on = s.ans === i, good = i === 0;
    out['s' + i] = !s.done ? (on ? 'selected' : 'idle') : good ? 'correct' : on ? 'wrong' : 'idle';
    out['n' + i] = !s.done ? '' : good && on ? 'Bạn chọn, đúng' : good ? 'Đáp án đúng' : on ? 'Bạn chọn' : '';
    out['pick' + i] = () => this.setState({ ans: i });
  }
  out.done = s.done; out.todo = !s.done && voice;
  out.cat = !s.done;
  out.noPick = s.ans < 0;
  out.locked = s.done || !voice;
  out.right = s.done && s.ans === 0;
  out.wrong = s.done && s.ans > 0;
  out.check = () => { this.stop(); this.setState({ done: true, line: 0 }); this.toTop(); };
  out.retry = () => { this.stop(); this.setState({ done: false, ans: -1, line: 0, one: 0, open: {} }); this.toTop(); };
""" + "%JA%" + r"""
  return out;
}
"""


def _choice(i, text):
    html = kit.choice(f'{text}<span class="state">{{{{ n{i} }}}}</span>', state=f"{{{{ s{i} }}}}", on=f"pick{i}", disabled="locked")
    return html[:html.index('<span class="state state-selected">')] + "</button>"


def build():
    ja = kit.Ja(hv_size=11)  # matches .say .jp.hv .h in CSS
    S, T = [("先", "TIÊN"), ("生", "SINH")], [("学", "HỌC"), ("生", "SINH")]
    lines = [("Tanaka", ["はじめまして。"], "Rất vui được gặp bạn."),
             ("Linh", ["はじめまして。リンです。"], "Rất vui được gặp anh. Tôi là Linh."),
             ("Tanaka", ["リンさんは", ("せんせい", S), "ですか。"], "Linh là giáo viên à?"),
             ("Linh", ["いいえ、", ("がくせい", T), "です。"], "Không, tôi là sinh viên.")]
    says = ""
    for n, (who, segs, vi) in enumerate(lines, 1):
        key = n == 4
        says += (f'<div class="say {"r " if who == "Linh" else ""}{"key " if key else ""}{{{{ cls{n} }}}}">'
                 f'<div class="who"><b>{who}</b><button type="button" class="icbtn" onClick="{{{{ r{n} }}}}" aria-pressed="{{{{ on{n} }}}}" '
                 f'aria-label="Nghe lại câu của {who}: {vi}">{kit.icon("sound")}</button></div>' +
                 ja.jp(segs, hv=True, size=21, cls="plain" if len(segs) == 1 else "") + f'<p class="vi">{vi}</p>' +
                 (f'<span class="keytag">{kit.icon("flag", 14, 2.6)}Câu trả lời nằm ở đây</span>' if key else "") + "</div>")
    player = ('<section class="player {{ playerCls }}" aria-label="Trình phát">' + kit.kana("listening") +
              kit.sc_if("cat", '<div class="catbox">' + kit.cat("headphones", 92) + "</div>") +
              '<div class="deck"><button type="button" class="play" onClick="{{ toggle }}" disabled="{{ silent }}" aria-label="{{ playLabel }}">' +
              kit.sc_if("stopped", kit.icon("play", 42, 2.4)) + kit.sc_if("playing", kit.icon("stop", 38, 2.4), False) + "</button>"
              '<div class="now" role="status"><b>{{ nowTitle }}</b><span class="wave {{ waveCls }}" aria-hidden="true">' + "<i></i>" * 6 +
              '</span><span class="sub">{{ nowSub }}</span></div></div>' +
              kit.segmented([("Bình thường", "{{ isNorm }}", "norm"), ("Nghe chậm", "{{ isSlow }}", "slow")], "Tốc độ") +
              '<button type="button" class="replay" onClick="{{ replay }}" disabled="{{ silent }}" aria-label="Nghe lại từ đầu">' + kit.icon("replay", 22, 2.2) + "<span>Nghe lại từ đầu</span></button></section>")
    novoice = kit.sc_if("noVoice", '<section class="novoice">' + kit.kana("listening") + f'<span class="badge" aria-hidden="true">{kit.icon("warn", 40, 2.6)}</span>' +
                        '<h2>Chưa nghe được</h2><p>Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.</p>'
                        '<button type="button" class="replay" style="padding: 0 24px" onClick="{{ ask }}">Mở cài đặt</button>' +
                        kit.sc_if("asked", '<p class="later" role="status">Cài xong thì quay lại đây.</p>', False) + "</section>", False)
    fb = lambda cls, ic, head: (f'<div class="fb {cls}" role="status">{kit.icon(ic, 24, 3.2)}<div><b>{head}</b>'
                                '<p>Linh trả lời mình là sinh viên: <span lang="ja" class="ja">いいえ、学生です。</span></p></div></div>')
    quiz = ('<section class="quiz"><h2>Linh làm gì?</h2>' + _choice(0, "Sinh viên") + _choice(1, "Giáo viên") +
            _choice(2, "Nhân viên công ty") + kit.sc_if("right", fb("", "check", "Đúng"), False) +
            kit.sc_if("wrong", fb("no", "cross", "Chưa đúng"), False) +
            kit.sc_if("wrong", kit.btn("Làm lại", "quiet", on="retry", icon_name="replay"), False) + "</section>")
    later = kit.sc_if("todo", '<p class="later">Lời thoại hiện sau khi kiểm tra.</p>')
    script = kit.sc_if("done", '<section class="script"><h2>Lời thoại</h2>' + says + "</section>", False)
    foot = kit.footer(kit.sc_if("todo", kit.btn("Kiểm tra", on="check", disabled="noPick")) +
                      kit.sc_if("done", kit.btn("Tiếp tục", href="Lesson1.dc.html"), False) +
                      kit.sc_if("noVoice", kit.btn("Về bài 1", href="Lesson1.dc.html"), False))
    body = (kit.topbar(close="Lesson1.dc.html") +
            '<main class="main scroll"><div class="intro"><h1>Nghe: Chào hỏi</h1><p>Tanaka và Linh gặp nhau lần đầu.</p></div>' +
            novoice + kit.sc_if("voice", player + quiz) + later + script + "</main>" + foot)
    return kit.page("S14 Nghe", body, ground=kit.SKILLS["listening"][3], height=844, css=CSS, cls="listen",
                    script=SCRIPT.replace("%JA%", ja.js()), props={"coGiong": {"editor": "boolean", "default": True}})
