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
  if (cfg.state.__scrollEnd) document.fonts.ready.then(() => root.querySelectorAll('.scroll').forEach(e => { e.scrollTop = e.scrollHeight; }));

  if (!location.search.includes('check')) return;
  // ---- checks ----
  const lum = c => { const [r, g, b] = c.map(v => { v /= 255; return v <= .03928 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; }); return .2126 * r + .7152 * g + .0722 * b; };
  const rgb = s => (s.match(/[\d.]+/g) || []).map(Number);
  const solid = s => { const c = rgb(s); return c.length === 3 || c[3] > .9 ? c.slice(0, 3) : null; };
  const bgOf = e => { for (; e; e = e.parentElement) { const c = solid(getComputedStyle(e).backgroundColor); if (c) return c; } return [255, 255, 255]; };
  document.fonts.ready.then(() => setTimeout(() => {
    const out = [], app = root.querySelector('.app'), A = app.getBoundingClientRect();
    const name = e => e.tagName.toLowerCase() + (e.className && e.className.baseVal === undefined ? '.' + String(e.className).trim().split(/\s+/).join('.') : '') + ' "' + (e.textContent || e.getAttribute('aria-label') || '').trim().slice(0, 24) + '"';
    const hidden = e => e.closest('[aria-hidden=true]') || getComputedStyle(e).visibility === 'hidden' || !e.getClientRects().length;
    app.querySelectorAll('*').forEach(e => {
      if (e.closest('svg') || hidden(e) || (e.closest('.scroll') && !e.matches('.scroll') && (e.getBoundingClientRect().bottom > e.closest('.scroll').getBoundingClientRect().bottom || e.getBoundingClientRect().top < e.closest('.scroll').getBoundingClientRect().top))) return;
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
      if (getComputedStyle(k).position !== 'absolute' || hidden(k.parentElement)) return;
      const K = k.getBoundingClientRect(), walk = document.createTreeWalker(k.parentElement, NodeFilter.SHOW_TEXT);
      for (let t; (t = walk.nextNode());) {
        if (k.contains(t) || !t.nodeValue.trim() || t.parentElement.closest('svg')) continue;
        const range = document.createRange(); range.selectNodeContents(t);
        for (const r of range.getClientRects()) if (r.right > K.left + 1 && r.left < K.right - 1 && r.bottom > K.top + 2 && r.top < K.bottom - 2) { out.push('UNDER KANA "' + t.nodeValue.trim().slice(0, 24) + '"'); return; }
      }
    });
    const main = app.querySelector('.main');
    if (main && !main.matches('.scroll') && main.scrollHeight > main.clientHeight + 1) out.push('CLIPPED main needs ' + (main.scrollHeight - main.clientHeight) + 'px more height');
    // Hán Việt labels of neighbouring kanji on one line must not touch ("HỌCSINH")
    // Columns keep 2px apart (HV_GAP in kit.py); flag only under 1px so subpixel rounding is not a false alarm
    const labs = [...app.querySelectorAll('.jp .ch > .h')].filter(h => !hidden(h)).map(h => [h, h.getBoundingClientRect()]);
    labs.forEach(([h, r], i) => {
      const nx = labs[i + 1];
      if (nx && Math.abs(nx[1].top - r.top) < 2 && nx[1].left - r.right < 1 && nx[1].left > r.left) out.push('HV TOUCH "' + h.textContent + '|' + nx[0].textContent + '" gap=' + (nx[1].left - r.right).toFixed(1));
    });
    // Height this state needs: let main and the app take their natural height, measure, put them back
    // A clipped state never has slack
    if (main && !main.matches('.scroll') && !out.some(x => x.startsWith('CLIPPED'))) {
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
    const pre = document.createElement('pre'); pre.id = 'report'; pre.textContent = JSON.stringify(out); document.body.appendChild(pre);
  }, 900));
})();
