// Local stand-in for support.js: renders a .dc.html template in the browser, for previews only.
(() => {
  const cfg = window.__preview;
  const root = document.getElementById('root');
  const tpl = document.getElementById('tpl').content;
  window.__errors = [];
  addEventListener('error', e => window.__errors.push(e.message));
  class DCLogic {
    constructor() { this.props = {}; this.state = this.state || {}; }
    setState(u, cb) { const n = typeof u === 'function' ? u(this.state, this.props) : u; this.state = { ...this.state, ...n }; draw(); cb && cb(); }
    forceUpdate() { draw(); }
  }
  let comp, missing = new Set();
  const get = (scope, path) => {
    if (path === 'true') return true; if (path === 'false') return false;
    let v = scope;
    for (const k of path.split('.')) { if (v == null || !(k in Object(v))) { missing.add(path); return undefined; } v = v[k]; }
    return v;
  };
  const whole = /^\{\{\s*([\w$.]+)\s*\}\}$/, any = /\{\{\s*([\w$.]+)\s*\}\}/g;
  const fill = (s, scope) => s.replace(any, (_, p) => { const v = get(scope, p); return v == null ? '' : v; });
  function build(node, scope, out) {
    if (node.nodeType === 3) { out.appendChild(document.createTextNode(fill(node.nodeValue, scope))); return; }
    if (node.nodeType !== 1) return;
    const tag = node.localName;
    const hole = a => { const m = (node.getAttribute(a) || '').match(whole); return m ? get(scope, m[1]) : undefined; };
    if (tag === 'helmet') return;
    if (tag === 'sc-if') { if (hole('value')) node.childNodes.forEach(c => build(c, scope, out)); return; }
    if (tag === 'sc-for') { (hole('list') || []).forEach((item, i) => node.childNodes.forEach(c => build(c, { ...scope, [node.getAttribute('as')]: item, $index: i }, out))); return; }
    const el = document.createElementNS(node.namespaceURI, tag);
    for (const { name, value } of node.attributes) {
      const m = value.match(whole);
      if (name.startsWith('on')) { if (m) { el.__h = el.__h || {}; el.__h[name] = get(scope, m[1]); } continue; }
      if (m) { const v = get(scope, m[1]); if (name === 'checked' || name === 'disabled') { if (v) el.setAttribute(name, ''); } else if (v != null) el.setAttribute(name, v); continue; }
      let v = fill(value, scope);
      if (name === 'href') v = v.replace(/^([\w-]+)\.dc\.html$/, '$1.html');
      el.setAttribute(name, v);
    }
    node.childNodes.forEach(c => build(c, scope, el));
    out.appendChild(el);
  }
  const handlers = el => { for (const n of Object.keys(el.__h || {})) el[n] = el.__h[n] || null; };
  function hydrate(el) { if (el.nodeType !== 1) return; handlers(el); el.childNodes.forEach(hydrate); }
  function morph(parent, next) {
    const a = [...parent.childNodes], b = [...next.childNodes];
    for (let i = 0; i < Math.max(a.length, b.length); i++) {
      const x = a[i], y = b[i];
      if (!y) { x.remove(); continue; }
      if (!x) { parent.appendChild(y); hydrate(y); continue; }
      const key = n => n.nodeType === 1 ? n.getAttribute('data-k') : null;
      if (x.nodeName !== y.nodeName || key(x) !== key(y)) { parent.replaceChild(y, x); hydrate(y); continue; }
      if (x.nodeType === 3) { if (x.nodeValue !== y.nodeValue) x.nodeValue = y.nodeValue; continue; }
      for (const { name } of [...x.attributes]) if (!y.hasAttribute(name)) x.removeAttribute(name);
      for (const { name, value } of y.attributes) if (x.getAttribute(name) !== value) x.setAttribute(name, value);
      if (x.type === 'checkbox') x.checked = y.hasAttribute('checked');
      for (const n of Object.keys(x.__h || {})) x[n] = null;
      x.__h = y.__h; handlers(x);
      morph(x, y);
    }
  }
  function draw() {
    const vals = { ...comp.props, ...(comp.renderVals ? comp.renderVals() : {}) };
    const next = document.createElement('div');
    tpl.childNodes.forEach(c => build(c, vals, next));
    morph(root, next);
  }
  const Component = new Function('DCLogic', document.getElementById('logic').textContent + '\nreturn Component;')(DCLogic);
  comp = new Component();
  comp.props = { ...cfg.props };
  comp.state = { ...(comp.state || {}), ...cfg.state };
  draw();
  comp.componentDidMount && comp.componentDidMount();
  window.__comp = comp;
  // {"__scrollEnd": true} or {"__scroll": px} in a state scrolls every .scroll element (previews only)
  const applyScroll = () => root.querySelectorAll('.scroll').forEach(e => {
    if (cfg.state.__scrollEnd) e.scrollTop = e.scrollHeight; else if (cfg.state.__scroll != null) e.scrollTop = cfg.state.__scroll;
  });
  // Expand the app to its natural height (nothing scrolls), and back. Returns the app height.
  let saved = null;
  window.__expand = on => {
    const app = root.querySelector('.app'), mains = [...app.querySelectorAll('.main')];
    if (on && !saved) {
      saved = [app, ...mains].map(e => [e, e.style.cssText, e.scrollTop]);
      mains.forEach(m => { m.style.flex = '0 0 auto'; m.style.overflow = 'visible'; });
      app.style.height = 'auto'; app.style.minHeight = '844px';
    } else if (!on && saved) {
      saved.forEach(([e, css]) => { e.style.cssText = css; });
      saved.forEach(([e, , top]) => { e.scrollTop = top; });
      saved = null;
    }
    return Math.ceil(app.getBoundingClientRect().height);
  };
  const check = location.search.includes('check'), full = location.search.includes('full');
  if (!check && !full) { document.fonts.ready.then(applyScroll); return; }

  // Fonts loaded and entrance motion finished, so nothing is measured or photographed mid-flight.
  // Endless animations (waveforms) are held at their first frame.
  const settle = async () => {
    do { document.body.offsetHeight; await document.fonts.ready; await new Promise(r => setTimeout(r, 30)); } while (document.fonts.status === 'loading');
    applyScroll();
    document.getAnimations().forEach(a => {
      if (a.effect && a.effect.getComputedTiming().endTime === Infinity) { a.pause(); a.currentTime = 0; } else a.finish();
    });
  };
  if (!check) { settle().then(() => window.__expand(true)); return; }
  // ---- checks ----
  const lum = c => { const [r, g, b] = c.map(v => { v /= 255; return v <= .03928 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; }); return .2126 * r + .7152 * g + .0722 * b; };
  const rgb = s => (s.match(/[\d.]+/g) || []).map(Number);
  const solid = s => { const c = rgb(s); return c.length === 3 || c[3] > .9 ? c.slice(0, 3) : null; };
  const bgOf = e => { for (; e; e = e.parentElement) { const c = solid(getComputedStyle(e).backgroundColor); if (c) return c; } return [255, 255, 255]; };
  settle().then(() => {
    const out = [], app = root.querySelector('.app');
    const name = e => e.tagName.toLowerCase() + (e.className && e.className.baseVal === undefined ? '.' + String(e.className).trim().split(/\s+/).join('.') : '') + ' "' + (e.textContent || e.getAttribute('aria-label') || '').trim().slice(0, 24) + '"';
    const hidden = e => e.closest('[aria-hidden=true]') || getComputedStyle(e).visibility === 'hidden' || !e.getClientRects().length;
    // scrolled out of its .scroll box (only happens in the 844 frame; the expanded pass sees everything)
    const away = e => {
      const s = e.closest('.scroll');
      if (!s || e === s || getComputedStyle(s).overflowY === 'visible') return false;
      const r = e.getBoundingClientRect(), S = s.getBoundingClientRect();
      return r.bottom > S.bottom + .5 || r.top < S.top - .5;
    };
    function elements() {
      const A = app.getBoundingClientRect();
      app.querySelectorAll('*').forEach(e => {
        if (e.closest('svg') || hidden(e) || away(e)) return;
        const r = e.getBoundingClientRect(), cs = getComputedStyle(e);
        if (r.right > A.right + .5 || r.left < A.left - .5 || r.bottom > A.bottom + .5) out.push('OUTSIDE ' + name(e) + ' r=' + Math.round(r.right) + ' b=' + Math.round(r.bottom));
        if (e.scrollWidth > e.clientWidth + 1 && e.clientWidth > 0 && cs.display !== 'inline' && !e.matches('.bleed,.fly-left,.fly-right,.fold,.jp,.jp *')) out.push('OVERFLOW-X ' + name(e));
        if (e.matches('a[href],button,input,label.swrow') && !e.matches('.jp .k,.sw') && (r.height < 47.5 || r.width < 47.5) && !e.disabled) out.push('TARGET ' + Math.round(r.width) + 'x' + Math.round(r.height) + ' ' + name(e));
        if ([...e.childNodes].some(n => n.nodeType === 3 && n.nodeValue.trim()) && !e.closest(':disabled')) {
          const fg = rgb(cs.color).slice(0, 3), bg = bgOf(e), L = [lum(fg), lum(bg)].sort((a, b) => b - a), k = (L[0] + .05) / (L[1] + .05);
          const big = parseFloat(cs.fontSize) >= 24 || (parseFloat(cs.fontSize) >= 18.6 && +cs.fontWeight >= 700);
          if (k < (big ? 3 : 4.5)) out.push('CONTRAST ' + k.toFixed(2) + ' ' + name(e));
        }
      });
      app.querySelectorAll('.card > .kana').forEach(k => {
        if (getComputedStyle(k).position !== 'absolute' || hidden(k.parentElement) || away(k)) return;
        const K = k.getBoundingClientRect(), walk = document.createTreeWalker(k.parentElement, NodeFilter.SHOW_TEXT);
        for (let t; (t = walk.nextNode());) {
          if (k.contains(t) || !t.nodeValue.trim() || t.parentElement.closest('svg')) continue;
          const range = document.createRange(); range.selectNodeContents(t);
          for (const r of range.getClientRects()) if (r.right > K.left + 1 && r.left < K.right - 1 && r.bottom > K.top + 2 && r.top < K.bottom - 2) { out.push('UNDER KANA "' + t.nodeValue.trim().slice(0, 24) + '"'); return; }
        }
      });
      // Hán Việt labels of neighbouring kanji on one line must not touch ("HỌCSINH")
      // Columns keep 2px apart (HV_GAP in kit.py); flag only under 1px so subpixel rounding is not a false alarm
      const labs = [...app.querySelectorAll('.jp .ch > .h')].filter(h => !hidden(h)).map(h => [h, h.getBoundingClientRect()]);
      labs.forEach(([h, r], i) => {
        const nx = labs[i + 1];
        if (nx && Math.abs(nx[1].top - r.top) < 2 && nx[1].left - r.right < 1 && nx[1].left > r.left) out.push('HV TOUCH "' + h.textContent + '|' + nx[0].textContent + '" gap=' + (nx[1].left - r.right).toFixed(1));
      });
    }
    // A visible Hán Việt or furigana label must stay 2px clear of other sentences' text, other labels and card borders
    function labels() {
      const seen = e => !e.closest('svg') && getComputedStyle(e).visibility !== 'hidden' && e.getClientRects().length;
      const near = (a, b) => a.left - 1.9 < b.right && a.right + 1.9 > b.left && a.top - 1.9 < b.bottom && a.bottom + 1.9 > b.top;
      const layer = e => e.closest('.scrim');
      const labs = [...app.querySelectorAll('.jp .h, .jp .rt')].filter(seen).map(e => ({ e, r: e.getBoundingClientRect(), jp: e.closest('.jp') }));
      if (!labs.length) return;
      const texts = [], walk = document.createTreeWalker(app, NodeFilter.SHOW_TEXT);
      for (let t; (t = walk.nextNode());) {
        const e = t.parentElement;
        if (!t.nodeValue.trim() || !seen(e) || e.closest('.jp .h, .jp .rt')) continue;
        const range = document.createRange(); range.selectNodeContents(t);
        for (const r of range.getClientRects()) texts.push({ e, r, s: t.nodeValue.trim().slice(0, 24) });
      }
      const edges = [];
      app.querySelectorAll('*').forEach(e => {
        if (!seen(e) || e.closest('.jp')) return;
        const cs = getComputedStyle(e), r = e.getBoundingClientRect();
        for (const side of ['Top', 'Right', 'Bottom', 'Left']) {
          const w = parseFloat(cs['border' + side + 'Width']), c = rgb(cs['border' + side + 'Color']);
          if (w < 2 || (c.length > 3 && c[3] === 0)) continue;
          const b = { left: r.left, right: r.right, top: r.top, bottom: r.bottom };
          if (side === 'Top') b.bottom = r.top + w; else if (side === 'Bottom') b.top = r.bottom - w;
          else if (side === 'Left') b.right = r.left + w; else b.left = r.right - w;
          edges.push({ e, r: b });
        }
      });
      labs.forEach((l, i) => {
        const say = x => out.push('HV OVERLAP ' + (l.e.matches('.rt') ? 'furigana' : 'label') + ' "' + l.e.textContent + '" / ' + x);
        const t = texts.find(t => !l.jp.contains(t.e) && layer(t.e) === layer(l.e) && near(l.r, t.r));
        if (t) say('text "' + t.s + '"');
        const b = edges.find(b => layer(b.e) === layer(l.e) && near(l.r, b.r));
        if (b) say('border ' + name(b.e));
        labs.forEach((m, j) => {
          if (j <= i || layer(m.e) !== layer(l.e) || !near(l.r, m.r)) return;
          if (l.e.matches('.h') && m.e.matches('.h') && Math.abs(l.r.top - m.r.top) < 2) return;  // same line: HV TOUCH
          say('label "' + m.e.textContent + '"');
        });
      });
    }
    // The 844 frame: main really scrolls, what follows it is inside the frame, and the end can be read above it
    function frame(sm, natural) {
      const A = app.getBoundingClientRect(), after = [];
      for (let e = sm.nextElementSibling; e; e = e.nextElementSibling) if (!e.matches('.scrim') && e.getClientRects().length) after.push(e);
      after.forEach(e => { const r = e.getBoundingClientRect(); if (r.bottom > A.bottom + .5 || r.top < A.top - .5) out.push('FOOT OUTSIDE ' + name(e) + ' b=' + Math.round(r.bottom)); });
      const top = sm.scrollTop;
      sm.scrollTop = 1e6;
      const oy = getComputedStyle(sm).overflowY;
      if (natural > A.height + 1 && !(sm.scrollTop > 0 && (oy === 'auto' || oy === 'scroll'))) out.push('NO SCROLL main: content is ' + natural + 'px, frame is ' + Math.round(A.height) + 'px');
      const limit = Math.min(sm.getBoundingClientRect().bottom, A.bottom, ...after.map(e => e.getBoundingClientRect().top));
      let low = 0, who = null;
      sm.querySelectorAll('*').forEach(e => {
        if (e.closest('svg') || hidden(e) || /absolute|fixed/.test(getComputedStyle(e).position)) return;
        const b = e.getBoundingClientRect().bottom;
        if (b > low) { low = b; who = e; }
      });
      if (who && low > limit + .5) out.push('COVERED ' + Math.round(low - limit) + 'px of the last content stays under the footer: ' + name(who));
      sm.scrollTop = top;
    }

    const main = app.querySelector('.main'), scroll = app.querySelector('.main.scroll');
    elements();
    if (scroll) {
      const natural = window.__expand(true);
      elements(); labels();
      window.__expand(false);
      frame(scroll, natural);
    } else {
      labels();
    }
    const A = app.getBoundingClientRect();
    if (main && !scroll && main.scrollHeight > main.clientHeight + 1) out.push('CLIPPED main needs ' + (main.scrollHeight - main.clientHeight) + 'px more height');
    // Height this state needs: let main and the app take their natural height, measure, put them back
    // A clipped state never has slack
    if (main && !scroll && !out.some(x => x.startsWith('CLIPPED'))) {
      const ms = main.style.cssText, as = app.style.cssText;
      main.style.flex = '0 0 auto'; app.style.height = 'auto';
      const fit = Math.max(844, Math.ceil(app.getBoundingClientRect().height / 4) * 4);
      // Absolutely positioned content (Path) does not count towards natural height; if it hangs below main, the fit is unknown
      const end = main.getBoundingClientRect().bottom;
      const loose = [...main.querySelectorAll('*')].some(e => e.offsetParent && main.contains(e.offsetParent) && !e.parentElement.closest('.card') &&
        getComputedStyle(e).position === 'absolute' && e.getBoundingClientRect().bottom > end + 1);
      main.style.cssText = ms; app.style.cssText = as;
      if (!loose && fit < A.height - 8) out.push('SLACK ' + Math.round(A.height - fit) + 'px empty, fits in ' + fit + 'px');
    }
    missing.forEach(m => out.push('HOLE ' + m));
    window.__errors.forEach(m => out.push('JS ' + m));
    const pre = document.createElement('pre'); pre.id = 'report'; pre.hidden = true;
    pre.dataset.full = window.__expand(true); window.__expand(false);
    pre.textContent = JSON.stringify([...new Set(out)]); document.body.appendChild(pre);
  });
})();
