"""S03 Lộ trình (UC02). Lessons as karuta cards along a winding path: kana done, lesson 1 in progress, 2-5 open."""
import kit

# "end" is the same screen scrolled to the bottom (preview only)
STATES = {"": {}, "end": {"state": {"__scrollEnd": True}}}

CSS = """
.pathp .main{display:block;padding:0}
.road{position:relative;height:1140px}
.head{position:absolute;left:20px;right:20px;top:20px}
.head h1{font-size:34px;line-height:1.15}
.head p{margin-top:4px;font-size:13px}
.trail{position:absolute;left:0;top:0;width:390px;height:1140px;pointer-events:none}
.stop.card{position:absolute;width:252px;min-height:112px;--w:6px;--r:18px;padding:10px 10px 8px;display:grid;grid-template-columns:74px minmax(0,1fr);column-gap:8px;align-content:center;align-items:center;justify-items:start;justify-content:stretch;text-align:left;border-color:#2D6F8E;font:500 15px/1.45 'Be Vietnam Pro',sans-serif}
button.stop{cursor:pointer}
.stop .glyph{grid-row:1/span 3;justify-self:center;display:flex;flex-direction:column;align-items:center;font:600 36px/1.2 'Klee One',serif;white-space:nowrap}
.stop .glyph i{font:800 13px/1.5 'Baloo 2',sans-serif;font-style:normal}
.stop .t{font:800 16px/1.3 'Baloo 2',sans-serif;padding-right:32px;min-height:30px;display:flex;align-items:center;text-wrap:balance}
.badge{position:absolute;top:6px;right:6px;width:30px;height:30px;border-radius:15px;background:#2D6F8E;color:#fff;display:grid;place-items:center;font:800 17px/1 'Baloo 2',sans-serif}
.tags{display:flex;gap:4px;margin-top:2px}
.tags span{padding:1px 8px;border-radius:9px;background:#E3F4FB;font:700 12px/1.5 'Be Vietnam Pro',sans-serif;white-space:nowrap}
.state{display:flex;align-items:center;gap:5px;margin-top:3px;font:700 13px/1.4 'Be Vietnam Pro',sans-serif}
.kanacard.card{border-color:#12663F}
.kanacard .badge{background:#12663F}
.kanacard .state{color:#12663F}
.kanacard .glyph{font-size:28px}
.kanacard .sub{font-size:12px;line-height:1.4}
.stop.now{--w:12px;--r:22px;border-color:#C4311C;display:flex;flex-direction:column;align-items:flex-start;gap:6px;width:250px;padding:12px 14px}
.now .badge{background:#C4311C;width:48px;height:48px;border-radius:24px;font-size:26px;top:8px;right:8px}
.now .glyph{flex-direction:row;align-items:flex-end;gap:8px;align-self:flex-start;font-size:60px}
.now .t{font-size:20px;padding:0}
.now .state{color:#AE2D19;margin:0}
.now .pips{gap:4px}.now .pips i{width:18px;height:24px}
.now .pips i.on{background:#C4311C}
.now .nxt{align-self:stretch;display:flex;align-items:center;justify-content:space-between;min-height:44px;margin-top:2px;padding:0 8px 0 14px;border-radius:22px;background:#FDE7E3;font:800 16px 'Baloo 2',sans-serif;color:#AE2D19}
.mascot{position:absolute;left:250px;top:330px;pointer-events:none}
"""


def _tags(g, m):
    return f'<span class="tags"><span>Genki {g}</span><span>Minna {m}</span></span>'


def _stop(n, x, y, rot, jp, hv, title, g, m):
    gl = f'<span class="glyph" lang="ja">{jp}' + (f'<i lang="vi">{hv}</i>' if hv else "") + "</span>"
    return (f'<button type="button" class="card stop" style="left:{x}px;top:{y}px;transform:rotate({rot}deg)">'
            f'<span class="badge">{n}</span>{gl}<span class="t">{title}</span>{_tags(g, m)}'
            '<span class="state">Chưa bắt đầu</span></button>')


def build():
    way = ("M250 156C420 160 420 330 270 330C200 330 190 390 140 420"
           "C-30 500 -30 634 130 634L260 634C420 634 420 774 260 774L130 774"
           "C-30 774 -30 914 130 914L260 914C420 914 420 1054 260 1054L140 1054")
    trail = ('<svg class="trail" viewBox="0 0 390 1140" aria-hidden="true" fill="none">'
             f'<path d="{way}" stroke="#fff" stroke-width="30" stroke-linecap="round"/>'
             f'<path d="{way}" stroke="#2D6F8E" stroke-width="5" stroke-linecap="round" stroke-dasharray="1 16"/></svg>')
    check = kit.icon("check", 18, 3.2)
    kana = ('<button type="button" class="card stop kanacard" style="left:118px;top:96px;transform:rotate(2deg)">'
            f'<span class="badge">{kit.icon("check", 18, 3.4)}</span><span class="glyph" lang="ja">あア</span>'
            '<span class="t">Ôn kana</span><span class="sub">Tuỳ chọn: hiragana, katakana</span>'
            f'<span class="state">{check}Đã xong</span></button>')
    now = ('<a class="card stop now" href="Lesson1.dc.html" style="left:20px;top:244px">'
           '<span class="badge">1</span><span class="glyph" lang="ja">人<i lang="vi">NHÂN</i></span>'
           '<span class="t">Bài 1: Giới thiệu bản thân</span>' + _tags(1, 1) +
           f'<span class="state">{kit.icon("pen", 18, 2.6)}Đang học, 2/8 phần</span>'
           + kit.pips(2, 8, label="Đã xong 2 trên 8 phần") +
           f'<span class="nxt">Học tiếp: Kanji{kit.icon("next", 22, 3)}</span></a>')
    stops = (_stop(2, 118, 586, 1.5, "これ", "", "Cái này, cái đó", 2, 2) +
             _stop(3, 20, 724, -1.5, "円", "VIÊN", "Địa điểm và giá tiền", 2, 3) +
             _stop(4, 118, 864, 1.5, "時", "THỜI", "Giờ giấc hằng ngày", 3, 4) +
             _stop(5, 20, 1004, -1.5, "行", "HÀNH", "Đi đâu, bằng gì", 3, 5))
    cat = '<div class="mascot">' + kit.cat("reach", 130) + "</div>"
    body = ('<main class="main scroll"><div class="road">' + trail +
            '<div class="head"><h1>Lộ trình N5</h1><p>Một lộ trình gộp Genki và Minna no Nihongo.</p></div>' +
            kana + now + stops + cat + "</div></main>" + kit.nav("Path"))
    return kit.page("S03 Lộ trình", body, ground=kit.GROUND["path"], height=844, css=CSS, cls="pathp")
