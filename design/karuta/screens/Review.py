"""S10 Ôn tập (UC09). One card owns the screen: flip, grade, next. Sample data: 15 of 18 cards
already reviewed in this session, one of them forgotten; three cards remain."""
import kit

STATES = {
    "": {},
    "back": {"state": {"flipped": True}},
    "second": {"state": {"queue": [1, 2], "step": 1, "flipped": True, "history": [{"queue": [0, 1, 2], "forgot": []}]}},
    "third": {"state": {"queue": [2], "step": 2, "flipped": True, "history": [{"queue": [1, 2], "forgot": []}]}},
    "finished": {"state": {"queue": [], "step": 3, "forgot": [0], "history": [{"queue": [2], "forgot": [0]}]}},
}

GRADES = [("Quên", "forgot", "left"), ("Khó", "hard", "down"), ("Được", "good", "up"), ("Dễ", "easy", "right")]

CSS = """
.review .main{padding:8px 20px 20px;gap:0}
.pile{position:relative;height:540px;margin-top:22px}
.under{position:absolute;inset:0;background:#fff;border:10px solid #1FA36B;border-radius:22px}
.pile{margin-left:4px;margin-right:4px}.under.a{transform:rotate(3deg) translate(0,4px)}.under.b{transform:rotate(-2.6deg) translate(0,6px)}
.pile .holder,.pile .flip{position:absolute;inset:0}
.face.card{position:absolute;justify-content:flex-start;padding:0;gap:0}
.front .word{font-size:112px;margin-top:118px}
.front .fold{position:absolute;left:0;right:0;bottom:0;margin:0;height:124px;font-size:15px}
.tapface{position:absolute;inset:0;z-index:2;border:0;background:transparent;border-radius:22px;cursor:pointer}
.back .reading{font:600 24px/1.4 'Klee One',serif;margin-top:66px}
.back .word{font-size:92px}
.back .meaning{font:800 30px/1.3 'Baloo 2',sans-serif;margin-top:14px}
.tools{display:flex;align-items:center;justify-content:center;gap:12px;margin-top:auto;margin-bottom:18px}
.tools .icbtn{background:#C9F0DD;box-shadow:none;width:56px;height:56px;border-radius:28px}
.tools .detail{display:flex;align-items:center;gap:4px;min-height:48px;padding:0 16px;font:800 17px 'Baloo 2',sans-serif;text-decoration:underline;text-underline-offset:4px}
.foot{margin-top:auto;display:flex;flex-direction:column;gap:6px}
.grades{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:8px}
.grade{min-height:76px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;padding:6px 2px;background:#fff;border:4px solid var(--g);border-radius:18px;cursor:pointer}
.grade b{font:800 19px/1.2 'Baloo 2',sans-serif}
.grade span{font:600 12px/1.25 'Be Vietnam Pro',sans-serif;text-align:center}
.grade:active{transform:scale(.96)}
.undo{height:48px;display:flex;justify-content:center}
.undo .btn{color:#12663F}
.review .done{align-items:center;text-align:center;gap:14px}
.done .cat{margin-top:6px}
.sum{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px;align-self:stretch}
.sum .card{min-height:104px;--w:6px;--r:16px;padding:8px 4px}
.sum .num{font-size:36px;line-height:1.15}
.sum .card span{font-size:13px}
.done .btn{align-self:stretch}
"""

SCRIPT = r"""
state = { queue: [0, 1, 2], step: 0, flipped: false, leaving: '', forgot: [], history: [] };
CARDS = [
  { a: '先', ha: 'TIÊN', b: '生', hb: 'SINH', reading: 'せんせい', meaning: 'giáo viên', hard: '3 ngày', good: '7 ngày', easy: '14 ngày' },
  { a: '大', ha: 'ĐẠI', b: '学', hb: 'HỌC', reading: 'だいがく', meaning: 'đại học', hard: '7 ngày', good: '14 ngày', easy: '30 ngày' },
  { a: '本', ha: 'BẢN', b: '', hb: '', reading: 'ほん', meaning: 'sách', hard: '1 ngày', good: '3 ngày', easy: '7 ngày' }
];
grade(kind, dir) {
  if (this.state.leaving || !this.state.flipped) return;
  const still = typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;
  this.setState({ leaving: 'fly-' + dir });
  setTimeout(() => {
    const s = this.state;
    const [head, ...rest] = s.queue;
    const forgot = kind === 'forgot' && !s.forgot.includes(head) ? [...s.forgot, head] : s.forgot;
    this.setState({
      queue: kind === 'forgot' ? [...rest, head] : rest, forgot, step: s.step + 1, flipped: false, leaving: '',
      history: [...s.history, { queue: s.queue, forgot: s.forgot }]
    });
  }, still ? 0 : 260);
}
undo() {
  const s = this.state;
  if (!s.history.length || s.leaving) return;
  const prev = s.history[s.history.length - 1];
  this.setState({ queue: prev.queue, forgot: prev.forgot, history: s.history.slice(0, -1), step: s.step + 1, flipped: true });
}
renderVals() {
  const s = this.state;
  const left = s.queue.length;
  const done = 18 - left;
  const card = this.CARDS[left ? s.queue[0] : 0];
  const pips = [];
  for (let i = 0; i < 8; i++) pips.push({ c: i < Math.floor(done * 8 / 18) ? 'on' : '' });
  return {
    ...card,
    playing: left > 0, finished: left === 0,
    slotA: left > 0 && s.step % 2 === 0, slotB: left > 0 && s.step % 2 === 1,
    flipCls: s.flipped ? 'on' : '', leaving: s.leaving, deal: s.step ? 'deal' : '',
    front: !s.flipped, flipped: s.flipped,
    pips, count: done + '/18', underA: left > 2, underB: left > 1,
    canUndo: s.history.length > 0,
    reviewed: 18, forgotCount: 1 + s.forgot.length, remaining: left,
    flip: () => this.setState({ flipped: true }),
    undo: () => this.undo(),
    gForgot: () => this.grade('forgot', 'left'), gHard: () => this.grade('hard', 'down'),
    gGood: () => this.grade('good', 'up'), gEasy: () => this.grade('easy', 'right')
  };
}
"""


def _card(slot):
    """Two identical slots used in turn, so each new card mounts fresh and never shows its back."""
    kanji = ('<span class="word"><span><b lang="ja">{{ a }}</b>%s</span><span><b lang="ja">{{ b }}</b>%s</span></span>')
    front = ('<div class="face front card hero sk-vocab">' + kit.kana("vocab") +
             kanji % ("", "") + '<span class="fold" aria-hidden="true">' + kit.icon("replay", 34, 2.4) + '</span>'
             '<button type="button" class="tapface" onClick="{{ flip }}" aria-label="Lật thẻ {{ a }}{{ b }}"></button></div>')
    back = ('<div class="face back card hero sk-vocab">' + kit.kana("vocab") +
            '<span class="reading" lang="ja">{{ reading }}</span>' +
            kanji % ("<i>{{ ha }}</i>", "<i>{{ hb }}</i>") +
            '<p class="meaning">{{ meaning }}</p><div class="tools">' +
            kit.icbtn("sound", "Nghe từ {{ a }}{{ b }}") +
            '<a class="detail" href="Detail.dc.html">Xem chi tiết</a></div></div>')
    return (f'<sc-if value="{{{{ slot{slot} }}}}" hint-placeholder-val="{{{{ {"true" if slot == "A" else "false"} }}}}">'
            f'<div class="holder {{{{ deal }}}}" data-k="{slot}"><div class="holder {{{{ leaving }}}}"><div class="flip {{{{ flipCls }}}}"><div class="flip-in">{front}{back}</div></div></div></div></sc-if>')


def build():
    grades = "".join(
        f'<button type="button" class="grade" style="--g: {c}" onClick="{{{{ g{h} }}}}"><b>{label}</b><span>{when}</span></button>'
        for label, h, when, c in (("Quên", "Forgot", "trong phiên này", "#E8452F"), ("Khó", "Hard", "{{ hard }}", "#E57A00"),
                                  ("Được", "Good", "{{ good }}", "#1FA36B"), ("Dễ", "Easy", "{{ easy }}", "#2B6FE0")))
    undo = '<div class="undo">' + kit.sc_if("canUndo", kit.btn("Hoàn tác", "quiet", on="undo", icon_name="undo"), False) + "</div>"
    playing = ('<main class="main"><div class="pile bleed">' +
               kit.sc_if("underA", '<div class="under a"></div>') + kit.sc_if("underB", '<div class="under b"></div>') +
               _card("A") + _card("B") + '</div><div class="foot">' +
               kit.sc_if("front", kit.btn("Lật thẻ", on="flip")) +
               kit.sc_if("flipped", f'<div class="grades land" role="group" aria-label="Bạn nhớ từ này thế nào?">{grades}</div>', False) +
               undo + "</div></main>")
    tile = lambda hole, label, skill: (f'<div class="card small sk-{skill} land"><b class="num">{{{{ {hole} }}}}</b><span>{label}</span></div>')
    finished = ('<main class="main done">' + kit.cat("happy", 190) + "<h1>Xong phiên ôn</h1>" +
                '<div class="sum">' + tile("reviewed", "Đã ôn", "vocab") + tile("forgotCount", "Quên", "kanji") +
                tile("remaining", "Còn lại", "grammar") + "</div>" +
                '<div class="push"></div>' + kit.btn("Về Hôm nay", href="Main.dc.html") +
                kit.btn("Học tiếp: Kanji", "secondary", href="Lesson1.dc.html") + undo + "</main>")
    body = (kit.topbar(kit.pips_live(), "{{ count }}") + kit.sc_if("playing", playing) + kit.sc_if("finished", finished, False))
    return kit.page("S10 Ôn tập", body, ground=kit.SKILLS["vocab"][3], css=CSS, script=SCRIPT, cls="review")
