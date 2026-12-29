"""S06 学生 (UC04). Hero card, actions, one card per kanji, sound patterns, example, false friend."""
import kit

STATES = {"": {}, "not-added": {"state": {"added": False, "open": {"1": True, "2": True, "3": True}}},
          "end": {"state": {"__scrollEnd": True}}}

CSS = """
/* Han Viet gets its own line under the glyphs */
.jp.hv{line-height:64px}
.jp.hv .k{height:62px}
.jp.hv .h{top:44px;font-size:12px;line-height:16px;letter-spacing:.01em}
.jp.hv .ch{margin:0 5px}
.jp.hv .k .ch>span:first-child{text-underline-offset:4px}
.det .main{gap:14px;padding:10px 20px 20px}
.big.card{padding:16px 12px 14px;gap:0}
.big .reading{font:600 20px/1.4 'Klee One',serif}
.big .word{font-size:92px;margin-top:-2px}
.big h1{margin-top:10px;font-size:26px}
.big p{font-size:13px;color:#3F4C6B}
.det .acts{display:grid;grid-template-columns:auto 1fr;gap:12px}
.toggle{min-height:52px;font-size:17px}
.btn.toggle[aria-pressed=true]{background:#12663F;border-color:#12663F;color:#fff;animation:land .3s cubic-bezier(.16,1,.3,1) both}
.kj{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;margin-top:4px}
.kj .card{justify-content:flex-start;--k:30px;padding:10px 8px 12px;gap:8px}
.kj .word{font-size:52px}
.kj .kana{top:6px;right:6px}
.kj dl{margin:0;display:grid;grid-template-columns:auto 1fr;gap:4px 8px;align-self:stretch;text-align:left;align-items:start}
.kj dt{font:700 12px/22px 'Be Vietnam Pro',sans-serif;white-space:nowrap;color:#AE2D19}
.kj dd{margin:0;font:600 15px/22px 'Klee One',serif}
.kj dd span{display:block}
.sound{background:#FFA08A;border-radius:22px;padding:12px 12px 12px}
.sound h2{padding:0 4px 8px}
.sound a{display:flex;align-items:center;gap:8px;min-height:52px;padding:6px 8px 6px 14px;background:#fff;border-radius:16px;font-size:14px;line-height:1.4}
.sound a+a{margin-top:8px}
.sound a span{flex:1}
.sound a .ja{flex:none;font-size:16px}
.sec{display:flex;flex-direction:column;gap:4px}
/* room for furigana under the heading */
.say .jp.hv{--hv-above:16px}
.say{display:flex;align-items:center;gap:8px}
.say>div{flex:1;min-width:0}
.say p+p{margin-top:8px}
.say .icbtn{color:#1B4FA8}
.false{background:#fff;border-radius:22px;padding:14px 16px;box-shadow:0 8px 16px -10px rgba(35,48,77,.5);display:flex;flex-direction:column;gap:10px}
.false .w{display:flex;align-items:center;gap:16px}
.false .w>div{display:flex;flex-direction:column;align-items:center}
.false .word{font-size:34px}
.false .rd{font:600 13px/1.4 'Klee One',serif}
.false .warn{display:flex;gap:10px;background:#FFE7A8;border-radius:14px;padding:10px 12px;font-weight:700;font-size:14px}
"""


def build():
    ja = kit.Ja(hv_size=12, hv_ls=.01)  # matches .jp.hv .h in CSS
    hero = ('<div class="card hero sk-vocab big">' + kit.kana("vocab") + '<span class="reading" lang="ja">がくせい</span>' +
            kit.word([("学", "HỌC"), ("生", "SINH")]) + "<h1>sinh viên, học sinh</h1><p>Bài 1: Giới thiệu bản thân</p></div>")
    acts = '<div class="acts">' + kit.btn("Nghe", "secondary", icon_name="sound") + kit.btn("Tập viết", href="Write.dc.html") + "</div>"
    add = ('<button type="button" class="btn secondary toggle" aria-pressed="{{ added }}" onClick="{{ toggle }}">' +
            kit.sc_if("notAdded", kit.icon("plus", 22, 2.6) + "<span>Thêm vào thẻ ôn</span>") +
            kit.sc_if("added", kit.icon("check", 22, 3.2) + "<span>Đã thêm vào thẻ ôn</span>", False) + "</button>")

    def kanji(ch, hv, on, kun):
        v = lambda xs: "".join(f"<span>{x}</span>" for x in xs)
        return kit.card("small", "kanji", '<dl><dt>Âm On</dt><dd lang="ja">' + v(on) + '</dd><dt>Âm Kun</dt><dd lang="ja">' + v(kun) + "</dd></dl>",
                        chars=[(ch, hv)])

    kj = '<div class="kj">' + kanji("学", "HỌC", ["がく"], ["まなぶ"]) + kanji("生", "SINH", ["せい", "しょう"], ["いきる", "うまれる"]) + "</div>"
    hint = lambda text, ex: (f'<a href="HanViet.dc.html"><span>{text}</span><span class="ja" lang="ja">{ex}</span>{kit.icon("next", 20, 2.6)}</a>')
    sound = ('<section class="sound"><h2>Quy luật âm</h2>' + hint("Đuôi -c thường thành く", "がく") +
             hint("Đuôi -nh thường thành âm dài", "せい") + "</section>")
    sentence = ja.jp([("わたし", [("私", "TƯ")]), "は", ("がくせい", [("学", "HỌC"), ("生", "SINH")]), "です。"], hv=True)
    example = ('<section class="sec"><h2>Ví dụ</h2><div class="say"><div>' + sentence + "<p>Tôi là sinh viên.</p></div>" +
               kit.icbtn("sound", "Nghe câu: Tôi là sinh viên.") + "</div></section>")
    false = ('<section class="false"><h2>Từ liên quan</h2><div class="w"><div><span class="rd" lang="ja">べんきょう</span>' +
             kit.word([("勉", "MIỄN"), ("強", "CƯỠNG")]) + '</div><p>việc học, học tập</p></div>'
             '<p class="warn" role="note">' + kit.icon("warn", 22) +
             '<span>Dễ nhầm: <span class="ja" lang="ja">勉強</span> nghĩa là học tập, không phải miễn cưỡng.</span></p></section>')
    body = (kit.topbar(close="Lesson1.dc.html") + '<main class="main scroll">' + hero + add + kj + sound + example + false + "</main>" + kit.footer(acts))
    script = ("state = { open: {}, added: true };\nrenderVals() { const out = { added: this.state.added, notAdded: !this.state.added,\n"
              "toggle: () => this.setState({ added: !this.state.added }) };\n" + ja.js() + "\nreturn out; }")
    return kit.page("S06 学生", body, ground=kit.SKILLS["vocab"][3], height=844, css=CSS, script=script, cls="det")
