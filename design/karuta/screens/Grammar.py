"""S05 Ngữ pháp (UC03). The pattern is the hero on a blue card, then three example sentences."""
import kit

STATES = {"": {}, "furigana": {"state": {"open": {str(k): True for k in range(1, 7)}}},
          "end": {"state": {"__scrollEnd": True}}}

CSS = """
/* Han Viet gets its own line under the glyphs */
.jp.hv{line-height:64px}
.jp.hv .k{height:62px}
.jp.hv .h{top:44px;font-size:12px;line-height:16px;letter-spacing:.01em}
.jp.hv .ch{margin:0 5px}
.jp.hv .k .ch>span:first-child{text-underline-offset:4px}
.gram .main{gap:14px;padding:10px 20px 20px}
.hero-wrap{position:relative;margin-top:56px}
.hero-wrap>.cat{position:absolute;left:18px;bottom:100%;margin-bottom:-12px;z-index:2;pointer-events:none}
.pattern{position:relative;background:#2B6FE0;color:#fff;border-radius:22px;padding:18px 16px 16px;box-shadow:0 10px 20px -10px rgba(35,48,77,.55);display:flex;flex-direction:column;gap:14px}
.pattern .top{display:flex;align-items:center;justify-content:flex-end;gap:10px;font:800 17px 'Baloo 2',sans-serif;min-height:40px}
.pattern .kana{position:static;background:#fff;color:#1B4FA8;--k:40px}
.pattern h1{display:flex;justify-content:center;align-items:flex-start;gap:2px;font:600 34px/1 'Klee One',serif}
.pattern h1>span{padding:0 4px;display:flex;flex-direction:column;align-items:center;gap:8px}
.pattern h1 b{display:grid;place-items:center;height:68px;font-weight:600}
.pattern .slot b{width:66px;background:#fff;color:#1B4FA8;border-radius:12px;font:800 40px 'Baloo 2',sans-serif;transform:rotate(-4deg)}
.pattern .slot+span+.slot b{transform:rotate(3.5deg)}
.pattern small{font:700 13px/1.3 'Be Vietnam Pro',sans-serif;white-space:nowrap}
.pattern .means{text-align:center;font:800 24px/1.25 'Baloo 2',sans-serif}
.explain{padding:0 2px}
.explain .ja{font-size:17px}
.hint{font-size:13px;margin-bottom:-4px}
.ex{display:flex;flex-direction:column;background:#fff;border:5px solid #2B6FE0;border-radius:18px;padding:2px 6px 6px 12px;box-shadow:0 8px 16px -10px rgba(35,48,77,.5)}
.ex .nw{white-space:nowrap}
.ex .foot{display:flex;align-items:center;gap:8px;margin-top:4px}
.ex .foot p{flex:1;font-size:14px;line-height:1.4}
.ex.a{margin-right:14px}.ex.b{margin-left:14px}.ex.c{margin-right:14px}
.ex .icbtn{background:#E4EEFD;color:#1B4FA8;box-shadow:none}
.ex .icbtn:active{transform:scale(.9)}
"""


def build():
    ja = kit.Ja(hv_size=12, hv_ls=.01)  # matches .jp.hv .h in CSS
    watashi = ("わたし", [("私", "TƯ")])
    examples = [
        (["<span class=nw>", watashi, "は</span><span class=nw>", ("がくせい", [("学", "HỌC"), ("生", "SINH")]), "です。</span>"], "Tôi là sinh viên."),
        (["<span class=nw>", ("たなか", [("田", "ĐIỀN"), ("中", "TRUNG")]), "さんは</span><span class=nw>", ("せんせい", [("先", "TIÊN"), ("生", "SINH")]), "です。</span>"], "Anh Tanaka là giáo viên."),
        (["<span class=nw>", watashi, "は</span><span class=nw>ベトナム", ("じん", [("人", "NHÂN")]), "です。</span>"], "Tôi là người Việt Nam."),
    ]
    ex = "".join(f'<div class="ex {side}">{ja.jp(s, hv=True, size=21)}<div class="foot"><p>{vi}</p>'
                 f'{kit.icbtn("sound", "Nghe câu: " + vi)}</div></div>' for side, (s, vi) in zip("abc", examples))
    part = lambda cls, big, small: f'<span class="{cls}"><b>{big}</b><small lang="vi">{small}</small></span>'
    hero = ('<div class="hero-wrap">' + kit.cat("peek", 74, label="") +
            '<div class="pattern sk-grammar"><div class="top"><span>Ngữ pháp</span>' + kit.kana("grammar") + "</div>" +
            '<h1 lang="ja" aria-label="A は B です">' +
            part("slot", "A", "chủ đề") + part("", "は", "đọc “wa”") + part("slot", "B", "là gì") + part("", "です", "lịch sự") +
            '</h1><p class="means">A là B</p></div></div>')
    explain = ('<p class="explain"><span class="ja" lang="ja">は</span> đánh dấu chủ đề của câu; làm trợ từ thì đọc là “wa”, không phải “ha”. '
               '<span class="ja" lang="ja">です</span> đứng cuối câu, giúp câu lịch sự.</p>')
    body = (kit.topbar(kit.pips(2, 8), "2/8", close="Lesson1.dc.html") + '<main class="main scroll">' + hero + explain +
            '<p class="hint muted">Chạm vào chữ Hán để hiện cách đọc.</p>' + ex +
            "</main>" + kit.footer(kit.btn("Đã hiểu, làm bài tập", href="Exercise.dc.html")))
    script = "state = { open: {} };\nrenderVals() { const out = {};\n" + ja.js() + "\nreturn out; }"
    return kit.page("S05 Ngữ pháp", body, ground=kit.SKILLS["grammar"][3], height=844, css=CSS, script=script, cls="gram")
