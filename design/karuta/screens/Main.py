"""S02 Hôm nay. State '' = cards due, 'nothing-due' = prop conThe false."""
import kit

STATES = {"": {}, "nothing-due": {"props": {"conThe": False}}}

GREEN = "#1FA36B"

CSS = """
.home h1{position:absolute;left:20px;top:22px;font-size:38px;line-height:1.1}
.due{position:absolute;left:20px;top:70px;font:700 19px/1.3 'Baloo 2',sans-serif}
.next{position:absolute;left:20px;top:100px;font-size:15px}
.stage{position:absolute;left:0;top:0;width:390px;height:844px;pointer-events:none}
.grab{position:absolute;left:52px;top:164px;width:216px;height:314px;border-radius:22px;transform:rotate(-5deg)}
.cta{position:absolute;left:20px;right:20px;top:556px}
.lesson{position:absolute;left:12px;right:12px;top:628px;height:132px;border-radius:22px;background:#12663F;color:#fff;padding:14px 16px}
.lesson h2{font-size:18px}
.lrow{display:flex;justify-content:space-between;align-items:flex-end;margin-top:10px}
.lrow p{font-size:13px;line-height:1.35}
.bar{display:flex;gap:4px;margin:4px 0 8px}
.bar i{width:17px;height:8px;border-radius:4px;background:#4F9275}
.bar i.on{background:#FFC93C}
.home .cta.rest{top:604px}
.lesson.rest{top:676px;height:84px;padding:12px 16px}
.lesson.rest .lrow{justify-content:flex-start;align-items:center;gap:12px;margin-top:8px}
.lesson.rest .bar{margin:0}
.go{display:flex;align-items:center;height:48px;padding:0 22px;border-radius:24px;background:#fff;font:800 17px 'Baloo 2',sans-serif}
.go,a.go:hover{color:#12663F}
.home .nav{position:absolute;left:0;right:0;bottom:0}
.paw{transform-origin:118px 128px;animation:reach 1.6s cubic-bezier(.16,1,.3,1) .3s 1}
.topcard{transform-origin:150px 420px;animation:grab 1.6s cubic-bezier(.16,1,.3,1) .3s 1}
@keyframes reach{0%,45%,100%{transform:none}62%{transform:translate(-6px,-7px) rotate(5deg)}}
@keyframes grab{0%,52%,100%{transform:none}68%{transform:rotate(-2.5deg) translateY(-4px)}}
"""


def _circle(x, y, r, ch, fill):
    return (f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" stroke="none"/>'
            f'<text class="ja" x="{x}" y="{y + r * .42:.0f}" font-size="{r * 1.18:.0f}" fill="#fff" stroke="none" text-anchor="middle">{ch}</text>')


def _due_stage():
    cat = kit.cat_group("reach", "translate(206 368) scale(.99)")
    return f"""<svg class="stage" viewBox="0 0 390 844" role="img" aria-label="Thẻ karuta 学生, HỌC SINH, và chú mèo đang với tay lấy thẻ">
<g stroke="{GREEN}" stroke-width="10" fill="#fff">
<g transform="rotate(-17 130 330)"><rect x="42" y="170" width="190" height="280" rx="18"/></g>
<g transform="rotate(13 235 290)"><rect x="142" y="142" width="196" height="284" rx="18"/>
<text class="ja" x="284" y="236" font-size="58" fill="#23304D" stroke="none" text-anchor="middle">本</text>{_circle(301, 178, 21, "ご", GREEN)}</g>
</g>
<g class="topcard"><g transform="rotate(-5 165 324)">
<rect x="50" y="160" width="228" height="326" rx="22" fill="#fff" stroke="{GREEN}" stroke-width="12"/>
{_circle(236, 203, 27, "ご", GREEN)}
<text class="ja" x="164" y="318" font-size="86" fill="#23304D" text-anchor="middle" lang="ja">学生</text>
<g font-family="Baloo 2" font-weight="800" font-size="22" fill="#23304D" text-anchor="middle"><text x="121" y="358">HỌC</text><text x="207" y="358">SINH</text></g>
<path d="M56 396Q164 382 272 396V462Q272 480 254 480H74Q56 480 56 462Z" fill="#C9F0DD"/>
<path d="M56 396Q164 382 272 396" fill="none" stroke="{GREEN}" stroke-width="4"/>
<path d="M140 438q24-22 48 0m0 0l-1-13m1 13l-13-1" fill="none" stroke="#12663F" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
</g></g>
{cat}
</svg>"""


def _rest_stage():
    back = lambda dx, dy, rot: (f'<g transform="translate({dx} {dy}) rotate({rot} 195 400)">'
                                f'<rect x="72" y="318" width="246" height="170" rx="20" fill="#fff" stroke="{GREEN}" stroke-width="10"/>'
                                '<rect x="88" y="334" width="214" height="138" rx="10" fill="#C9F0DD"/></g>')
    cat = kit.cat_group("sleep", "translate(69 202) scale(1.1)")
    return (f'<svg class="stage" viewBox="0 0 390 844" role="img" aria-label="Chú mèo đang ngủ trên chồng thẻ đã úp">'
            f'{back(-10, 34, -5)}{back(8, 18, 4)}{back(0, 0, 0)}'
            f'<circle cx="195" cy="412" r="30" fill="#fff" stroke="{GREEN}" stroke-width="6"/><circle cx="195" cy="412" r="12" fill="{GREEN}"/>{cat}</svg>')


def build():
    lesson = lambda go: ('<section class="lesson dark"><h2>Bài 1: Giới thiệu bản thân</h2><div class="lrow"><div>'
                         '<p>Đã xong 2/8 phần</p><div class="bar" aria-hidden="true"><i class="on"></i><i class="on"></i><i></i><i></i><i></i><i></i><i></i><i></i></div>'
                         f'<p>Tiếp theo: <strong>Kanji</strong></p></div>{go}</div></section>')
    due = ('<h1>Hôm nay</h1><p class="due">18 thẻ đến hạn ôn</p>' + _due_stage() +
           '<a class="grab" href="Review.dc.html" aria-label="Lật thẻ trên cùng để ôn"></a>' +
           kit.btn("Ôn 18 thẻ", href="Review.dc.html", cls="cta") +
           lesson('<a class="go" href="Lesson1.dc.html">Học tiếp</a>'))
    rest = ('<h1>Hôm nay</h1><p class="due">Hết thẻ đến hạn</p><p class="next">Lần ôn tiếp theo: ngày mai</p>' + _rest_stage() +
            kit.btn("Học tiếp: Kanji", href="Lesson1.dc.html", cls="cta rest") +
            '<section class="lesson rest dark"><h2>Bài 1: Giới thiệu bản thân</h2><div class="lrow">'
            '<div class="bar" aria-hidden="true"><i class="on"></i><i class="on"></i><i></i><i></i><i></i><i></i><i></i><i></i></div><p>Đã xong 2/8 phần</p></div></section>')
    body = kit.sc_if("due", due) + kit.sc_if("rest", rest, False) + kit.nav("Main")
    return kit.page("S02 Hôm nay", body, css=CSS, cls="home",
                    props={"conThe": {"editor": "boolean", "default": True}},
                    script="renderVals() { const due = this.props.conThe ?? true; return { due, rest: !due }; }")
