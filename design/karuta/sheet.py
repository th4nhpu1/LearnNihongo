import sys, os, subprocess
BASE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(BASE, "kit"))
import kit, cat
cells = "".join(f'<figure style="margin:0;width:300px;height:340px;display:flex;flex-direction:column;align-items:center;justify-content:flex-end;gap:10px;background:#FFC93C;border-radius:16px;padding:12px;box-sizing:border-box">{cat.cat(p, 200)}<figcaption style="font:700 16px sans-serif">{p}</figcaption></figure>' for p in cat.POSES)
small = "".join(cat.cat(p, 80) for p in cat.POSES)
kit.shot_html("sheet-cat", f'<body style="margin:0;background:#fff;width:1240px"><div style="display:flex;flex-wrap:wrap;gap:8px;padding:8px">{cells}</div><div style="display:flex;gap:20px;align-items:flex-end;padding:30px 12px 12px;background:#9ADCF7">{small}</div>', 1240, 880)
