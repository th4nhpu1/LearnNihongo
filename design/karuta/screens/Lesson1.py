"""S04 Bài 1 (UC03). Eight parts as eight karuta cards: done, next, not started."""
import kit

# "end" is the same screen scrolled to the bottom (preview only)
STATES = {"": {}, "end": {"state": {"__scrollEnd": True}}}

CSS = """
.lessonp .main{gap:12px;padding:12px 20px 20px;overflow-y:auto;scrollbar-width:none}
.lessonp .main>*{flex:none}
.foot{flex:none;display:flex;flex-direction:column;padding:10px 20px 16px;background:#9ADCF7;box-shadow:0 -8px 14px -10px rgba(35,48,77,.45)}
.head{display:flex;flex-direction:column;gap:4px}
.head h1{font-size:28px;line-height:1.2}
.prog{display:flex;align-items:center;gap:10px;font:700 15px 'Baloo 2',sans-serif}
.grp{margin-top:6px}
.learn{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.part{align-items:flex-start;justify-content:flex-start;text-align:left;gap:2px}
.part b{font:800 19px/1.25 'Baloo 2',sans-serif}
.part .sub{font-size:13px;line-height:1.4;color:#3F4C6B}
.st{display:flex;align-items:center;gap:5px;margin-top:auto;padding-top:6px;font:700 13px/1.3 'Be Vietnam Pro',sans-serif;color:var(--tx)}
.done.card{min-height:128px;--k:34px}
.done .st svg{width:22px;height:22px;border-radius:11px;background:#12663F;color:#fff;padding:3px}
.done .st{color:#12663F}
.next.card{grid-column:1/-1;min-height:164px;--w:12px;--r:22px;--k:54px;padding:14px 16px}
.next b{font-size:34px}
.next .sub{font-size:15px}
.next .st{font:800 19px 'Baloo 2',sans-serif}
.next .cat{position:absolute;right:66px;bottom:2px}
.wide.card{flex-direction:row;align-items:center;min-height:80px;padding:8px 12px;--k:40px;gap:12px}
.wide .col{flex:1;display:flex;flex-direction:column}
.wide .kana{position:static;flex:none}
.wide .st{margin:0;padding:0;color:#3F4C6B}
.practice{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.todo.card{min-height:120px;--k:36px}
.todo b{min-height:36px;display:flex;align-items:center;padding-right:40px}
.todo .st{color:#3F4C6B}
"""

DONE = kit.icon("check", 22, 3.2) + "Đã xong"


def _part(skill, href, title, sub, state, cls, size="small", extra=""):
    status = {"done": DONE, "next": "Tiếp theo", "todo": "Chưa học"}[state]
    return kit.card(size, skill, f'<b>{title}</b><span class="sub">{sub}</span>{extra}<span class="st">{status}</span>',
                    href=href, cls=f"part {cls}")


def build():
    done = ["vocab", "grammar"]
    learn = ('<div class="learn">' +
             _part("vocab", "WordList.dc.html", "Từ vựng", "Người, nghề nghiệp, quốc tịch", "done", "done", "medium") +
             _part("grammar", "Grammar.dc.html", "Ngữ pháp", "Mẫu câu A は B です", "done", "done", "medium") +
             _part("kanji", "WordList.dc.html", "Kanji", "Âm đọc và Hán Việt", "next", "next", "hero", kit.cat("read", 84, label="")) +
             "</div>")
    wide = ('<a class="card small sk-exercise part wide" href="Exercise.dc.html"><span class="col"><b>Bài tập ngữ pháp</b>'
            '<span class="sub">Điền trợ từ</span></span><span class="st">Chưa học</span>' + kit.kana("exercise") + "</a>")
    practice = ('<div class="practice">' +
                _part("reading", "Reading.dc.html", "Đọc", "Đoạn tự giới thiệu ngắn", "todo", "todo") +
                _part("listening", "Listening.dc.html", "Nghe", "Hội thoại chào hỏi", "todo", "todo") +
                _part("speaking", "Speak.dc.html", "Nói", "Chào và tự giới thiệu", "todo", "todo") +
                _part("writing", "Write.dc.html", "Viết", "Theo thứ tự nét", "todo", "todo") + "</div>")
    keys = ["vocab", "grammar", "kanji", "exercise", "reading", "listening", "speaking", "writing"]
    head = ('<div class="head"><h1>Bài 1: Giới thiệu bản thân</h1><p class="small">Genki 1, Minna 1</p>'
            '<div class="prog">' + kit.pips(len(done), 8, keys, "Đã xong 2 trên 8 phần") + "<span>2/8 phần</span></div></div>")
    body = (f'<header class="topbar">{kit.icbtn("back", "Quay lại lộ trình", href="Path.dc.html")}</header>'
            '<main class="main scroll">' + head + '<h2 class="grp">Học bài</h2>' + learn + '<h2 class="grp">Luyện tập</h2>' + wide + practice +
            "</main>" + '<div class="foot">' + kit.btn("Học tiếp: Kanji", href="WordList.dc.html") + "</div>")
    return kit.page("S04 Bài 1", body, ground=kit.GROUND["path"], height=844, css=CSS, cls="lessonp")
