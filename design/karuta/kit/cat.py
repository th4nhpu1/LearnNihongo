"""Mão, the app's cat. One head, one ink line (3.5 units), white coat, dark left
ear patch, orange right flank and tail. Every pose is built from the parts below."""

INK = "#23304D"
ORANGE = "#F28C28"
PINK = "#FF9C8F"
_S = f'stroke="{INK}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"'


def _limb(d, w=24, fill="#fff"):
    """A limb with an unbroken outline: a fat ink line with a fill line on top."""
    return (f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="{w + 7}"/>'
            f'<path d="{d}" fill="none" stroke="{fill}" stroke-width="{w}"/>')


def _paw(x, y, rot=0, toes="down"):
    """Paw centred on (x, y). toes: where the two toe lines point."""
    t = "M-5 12v-7M5 12v-7" if toes == "down" else "M-5 -12v7M5 -12v7"
    return (f'<g transform="translate({x} {y}) rotate({rot})"><ellipse rx="15" ry="12.5" fill="#fff"/>'
            f'<path d="{t}" fill="none" stroke-width="2.5"/></g>')


def _eyes(kind):
    if kind in ("open", "down", "left"):
        dx, dy = {"open": (0, 0), "down": (1.5, 4), "left": (-3, 3)}[kind]
        return ('<g fill="#FFD23F" stroke-width="3"><ellipse cx="76" cy="74" rx="13" ry="14"/><ellipse cx="124" cy="74" rx="13" ry="14"/></g>'
                f'<g fill="{INK}" stroke="none"><ellipse cx="{74.5 + dx}" cy="{73 + dy}" rx="6.5" ry="9.5"/><ellipse cx="{122.5 + dx}" cy="{73 + dy}" rx="6.5" ry="9.5"/></g>'
                f'<g fill="#fff" stroke="none"><circle cx="{72.5 + dx}" cy="{69 + dy}" r="3"/><circle cx="{120.5 + dx}" cy="{69 + dy}" r="3"/></g>')
    if kind == "happy":   # arches
        return '<path d="M63 78Q76 62 89 78M111 78Q124 62 137 78" fill="none" stroke-width="5"/>'
    return '<path d="M63 72Q76 85 89 72M111 72Q124 85 137 72" fill="none" stroke-width="4.5"/>'  # closed


def _head(eyes="open", mouth="smile", band=False):
    """Head in a local box: x 33..167, y 6..126, centre line x = 100."""
    m = (f'<path d="M87 99Q100 124 113 99Q100 104 87 99Z" fill="{PINK}" stroke-width="3"/>' if mouth == "open"
         else '<path d="M100 98q-2 9 -11 6M100 98q2 9 11 6" fill="none" stroke-width="3"/>')
    extra = ""
    if band:
        extra = ('<path d="M160 50Q176 42 190 46L184 56L192 66Q174 66 162 60Z" fill="#fff"/>'
                 '<path d="M42 45Q100 28 159 45L163 62Q100 45 38 62Z" fill="#fff"/>'
                 '<circle cx="161" cy="54" r="7" fill="#fff"/>')
    return ('<path d="M46 62L48 14Q49 6 57 10L86 30Q101 27 115 31L144 12Q152 8 153 17L153 66C166 100 141 126 100 126C58 126 33 98 46 62Z" fill="#fff"/>'
            f'<path d="M47 58L48 14Q49 6 57 10L86 30Q92 46 78 58Q64 70 47 62Z" fill="{INK}"/>'
            f'<path d="M55 22L57 43L73 33Z" fill="{PINK}" stroke="none"/><path d="M144 22L126 33L145 46Z" fill="{PINK}" stroke="none"/>'
            + _eyes(eyes) +
            '<path d="M94 91h12l-6 7Z" fill="#E8452F" stroke-width="2.5"/>' + m +
            '<path d="M55 92L28 87M56 102L31 107M145 92L172 87M144 102L169 107" fill="none" stroke-width="2.5"/>' + extra)


def _tail(d="M140 196C176 204 188 180 178 158"):
    return _limb(d, 16, ORANGE)


def _body():
    """Sitting body under a head placed at the origin. Ground line y = 208."""
    return (_tail() +
            '<path d="M68 112C50 138 42 190 58 204Q100 214 142 204C158 190 150 138 132 112Z" fill="#fff"/>'
            f'<path d="M140 138C154 162 156 190 142 204Q132 208 120 209C106 180 112 148 140 138Z" fill="{ORANGE}" stroke="none"/>'
            '<path d="M68 112C50 138 42 190 58 204Q100 214 142 204C158 190 150 138 132 112" fill="none"/>')


def _front_legs():
    return ('<path d="M88 140V196M112 140V196" fill="none"/>' + _paw(80, 203) + _paw(120, 203))


def _reach():
    return ('<path d="M142 160C178 158 180 116 160 108C148 103 141 116 151 122C164 130 158 145 138 143Z" fill="#F28C28"/>'
            '<path d="M62 112C50 134 48 166 58 177Q100 186 148 176C166 150 150 108 116 102Z" fill="#fff"/>'
            '<path d="M140 116C158 132 160 156 148 175Q136 178 124 177C112 150 120 122 140 116Z" fill="#F28C28" stroke="none"/>'
            '<path d="M62 112C50 134 48 166 58 177Q100 186 148 176C166 150 150 108 116 102" fill="none"/>'
            '<path d="M124 177C118 160 122 146 136 142" fill="none"/>'
            '<path d="M88 138V167C76 168 76 180 88 180H103Q113 179 108 170Q104 167 104 162V136" fill="#fff"/>'
            '<path d="M88 180v-6M97 180v-6" fill="none" stroke-width="2.5"/>'
            + _head() +
            '<g class="paw"><path d="M80 126C62 122 48 104 34 88C24 74 2 82 8 99C14 108 22 108 28 112C40 134 58 152 82 150" fill="#fff"/>'
            '<path d="M12 89l9 6M21 81l6 9" fill="none" stroke-width="2.5"/></g>')


def _peek():
    # The edge the cat looks over is y = 118; the caller's card provides the edge.
    paw = lambda x: (f'<path d="M{x - 17} 117Q{x - 17} 103 {x} 103T{x + 17} 117V127Q{x + 17} 139 {x} 139T{x - 17} 127Z" fill="#fff"/>'
                     f'<path d="M{x - 6} 138v-9M{x + 6} 138v-9" fill="none" stroke-width="2.5"/>')
    return (f'<svg x="20" y="0" width="160" height="118" viewBox="20 0 160 118" overflow="hidden">{_head()}</svg>'
            f'<path d="M46 118H154" fill="none"/>' + paw(64) + paw(136))


def _sleep():
    return ('<path d="M52 128C38 74 92 40 142 44C204 48 232 94 214 128Q206 144 182 144H86Q60 144 52 128Z" fill="#fff"/>'
            f'<path d="M150 45C204 54 232 94 214 128C206 110 194 100 180 99C158 96 136 80 136 62C136 52 142 47 150 45Z" fill="{ORANGE}" stroke="none"/>'
            '<path d="M52 128C38 74 92 40 142 44C204 48 232 94 214 128Q206 144 182 144H86Q60 144 52 128Z" fill="none"/>'
            '<path d="M156 140C148 116 160 99 180 99C196 99 208 111 214 128" fill="none"/>'
            + _limb("M212 118C216 142 192 146 168 145L130 144", 17, ORANGE)
            + f'<g transform="translate(86 96) rotate(-9) scale(.82) translate(-100 -70)">{_head("closed")}</g>'
            + _paw(104, 141, -4, "down")
            + '<path d="M168 30h11l-11 12h11M188 6h15l-15 16h15" fill="none" stroke-width="3"/>')


def _happy():
    """Both paws up holding a card with a hanamaru (Japanese 'well done' mark)."""
    arm = _limb("M88 150C48 140 26 108 32 22", 20) + _limb("M112 150C152 140 174 108 168 22", 20)
    card = ('<rect x="30" y="-42" width="140" height="62" rx="12" fill="#fff" stroke="#1FA36B" stroke-width="8"/>'
            '<g fill="none" stroke="#E8452F" stroke-width="4" transform="translate(100 -12) scale(.9)">'
            '<path d="M1 -3c5 0 6 8 0 9c-8 1-12-8-7-13c6-7 18-4 19 5c1 11-11 18-21 13c-9-5-11-18-3-25c5-5 12-6 19-4"/>'
            '<path d="M-20 -8c-9-5-3-18 8-14c0-11 17-11 20-3c9-8 22 2 15 11c11 3 9 17-2 17c4 11-10 19-18 11c-4 10-20 9-21-2c-11 4-19-9-9-15"/></g>')
    return (_tail() + arm + _body()[len(_tail()):] + _paw(80, 203) + _paw(120, 203) + card
            + _head("happy", "open") + _paw(33, 18, -12, "up") + _paw(167, 18, 12, "up"))


def _headphones():
    band = f'<path d="M42 76C34 -26 166 -26 158 76" fill="none" stroke="{INK}" stroke-width="15"/><path d="M42 76C34 -26 166 -26 158 76" fill="none" stroke="#E57A00" stroke-width="8"/>'
    cup = lambda x: f'<rect x="{x}" y="58" width="24" height="44" rx="11" fill="#E57A00"/>'
    notes = ('<g fill="none" stroke-width="3.5"><path d="M188 44V20l14 6"/><ellipse cx="183" cy="45" rx="5.500" ry="4" fill="#23304D"/>'
             '<path d="M14 36V16"/><ellipse cx="9" cy="37" rx="5.500" ry="4" fill="#23304D"/></g>')
    return _body() + _front_legs() + band + _head("closed") + cup(30) + cup(146) + notes


def _brush():
    stroke = f'<path d="M16 216q18 7 40 -1" fill="none" stroke="{INK}" stroke-width="7"/>'
    brush = ('<g transform="translate(42 168) rotate(-14)">'
             '<rect x="-7" y="-58" width="14" height="70" rx="6" fill="#0B8C93"/>'
             '<rect x="-8" y="10" width="16" height="10" rx="2" fill="#FFD23F"/>'
             f'<path d="M-8 20Q-11 36 0 50Q11 36 8 20Z" fill="{INK}"/></g>')
    arm = _limb("M82 142C70 164 56 170 44 165", 19)
    return (_body() + '<path d="M112 140V196" fill="none"/>' + _paw(120, 203) + _paw(82, 203)
            + _head("left") + stroke + arm + brush + _paw(41, 164, 70, "down"))


def _read():
    card = ('<g transform="rotate(3 100 170)"><rect x="62" y="128" width="76" height="86" rx="10" fill="#fff" stroke="#8A4FD0" stroke-width="7"/>'
            '<path d="M78 150h44M78 166h44M78 182h28" fill="none" stroke="#23304D" stroke-width="4"/></g>')
    return (_body() + _paw(70, 206) + _paw(130, 206) + _head("down") + card
            + _limb("M62 146Q48 172 64 174", 17) + _limb("M138 146Q152 172 136 174", 17)
            + _paw(64, 174, 70) + _paw(136, 174, -70))


def _headband():
    brows = '<path d="M62 57l24 6M138 57l-24 6" fill="none" stroke-width="4"/>'
    fists = _limb("M70 150Q42 160 44 136", 19) + _limb("M130 150Q158 160 156 136", 19) + _paw(44, 132, -12, "up") + _paw(156, 132, 12, "up")
    return (_body() + _paw(80, 203) + _paw(120, 203) + _head("open", "smile", band=True) + brows + fists)


# pose: (drawing function, viewBox, Vietnamese alt text)
POSES = {
    "reach": (_reach, "0 0 180 190", "Mèo đang với tay lấy thẻ"),
    "peek": (_peek, "24 0 152 142", "Mèo ló đầu nhìn"),
    "sleep": (_sleep, "20 0 210 154", "Mèo đang ngủ cuộn tròn"),
    "happy": (_happy, "6 -68 188 290", "Mèo giơ thẻ ăn mừng"),
    "headphones": (_headphones, "0 -26 212 244", "Mèo đeo tai nghe"),
    "brush": (_brush, "0 0 200 224", "Mèo cầm bút lông đang viết"),
    "read": (_read, "24 0 166 224", "Mèo đang đọc thẻ"),
    "headband": (_headband, "20 0 176 224", "Mèo buộc khăn quyết tâm"),
}


def cat_group(pose, transform=""):
    """The cat as an SVG <g>, to place inside another <svg>."""
    t = f' transform="{transform}"' if transform else ""
    return f'<g{t} {_S}>{POSES[pose][0]()}</g>'


def cat(pose, width=160, cls="", style="", label=None):
    """A standalone <svg>. Height follows the pose's aspect. label='' hides it from readers."""
    _, vb, alt = POSES[pose]
    _, _, vw, vh = map(float, vb.split())
    label = alt if label is None else label
    a11y = f'role="img" aria-label="{label}"' if label else 'aria-hidden="true"'
    return (f'<svg class="cat {cls}" width="{width}" height="{round(width * vh / vw)}" viewBox="{vb}" {a11y} '
            f'style="display: block; flex: none; overflow: visible; {style}">{cat_group(pose)}</svg>')
