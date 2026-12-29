/*
 * The card page: reads the card out of the link the square carries and builds it on the page.
 * The format is the app's: #n:name|p:number|w:whatsapp|f:facebook|t:telegram|i:instagram|
 * l:linkedin|x:x|k:tiktok|s:snapchat|m:another+number|u:link - "+" is a space, %XX a character
 * the address cannot carry. Nothing is stored: the card lives in the link and nowhere else.
 */
(function (root) {
  var LABELS = {
    w: 'واتساب', f: 'فيسبوك', t: 'تليجرام', i: 'إنستجرام', l: 'لينكدإن',
    x: 'X', k: 'تيك توك', s: 'سناب شات', m: 'رقم آخر', u: 'رابط'
  };
  var BASES = {
    t: 'https://t.me/', i: 'https://instagram.com/', f: 'https://facebook.com/',
    l: 'https://linkedin.com/in/', x: 'https://x.com/', k: 'https://tiktok.com/@',
    s: 'https://snapchat.com/add/'
  };

  function unesc(s) {
    s = String(s || '').replace(/\+/g, ' ');
    try { return decodeURIComponent(s); } catch (e) { return s; }
  }

  /** The link's hash as a card: name, number and the rows he wrote, in the order he wrote them. */
  function decodeHash(hash) {
    var h = String(hash || '').replace(/^#/, '');
    var card = { name: '', number: '', photo: '', rows: [] };
    if (!h) return card;
    h.split('|').forEach(function (part) {
      var at = part.indexOf(':');
      if (at < 0) return;
      var key = part.slice(0, at), value = unesc(part.slice(at + 1)).trim();
      if (!value) return;
      if (key === 'n') { card.name = value; return; }
      if (key === 'p') { card.number = value; return; }
      if (key === 'ph') { card.photo = value; return; }
      card.rows.push({ key: key, label: LABELS[key] || LABELS.u, value: value, href: href(key, value) });
    });
    return card;
  }

  /** Where a row leads when it is tapped. */
  function href(key, value) {
    var v = String(value || '').trim();
    if (/^https?:\/\//i.test(v)) return v;
    if (key === 'w') {
      var digits = v.replace(/[^0-9]/g, '');
      if (digits) return 'https://wa.me/' + digits;
    }
    if (key === 'm') return 'tel:' + v.replace(/[^0-9+]/g, '');
    var handle = v.charAt(0) === '@' ? v.slice(1) : '';
    if (handle) return BASES[key] ? BASES[key] + handle : 'https://' + handle;
    if (v.indexOf('.') >= 0) return 'https://' + v;            // he typed a whole address
    if (key === 'l') return 'https://linkedin.com/' + (v.indexOf('in/') === 0 ? v : 'in/' + v);
    return BASES[key] ? BASES[key] + v : 'https://' + v;
  }

  /** The card as a contact file the phone can save. */
  function vcard(card) {
    var out = ['BEGIN:VCARD', 'VERSION:3.0', 'FN:' + (card.name || '3R Phone')];
    if (card.number) out.push('TEL;TYPE=CELL:' + card.number);
    card.rows.forEach(function (r) {
      if (r.key === 'm') out.push('TEL;TYPE=CELL:' + r.value);
      else out.push('URL:' + r.href);
    });
    out.push('END:VCARD');
    return out.join('\r\n') + '\r\n';
  }

  function initials(name) {
    var parts = String(name || '').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return '3R';
    return (parts[0].charAt(0) + (parts.length > 1 ? parts[1].charAt(0) : '')).toUpperCase();
  }

  function el(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text != null) n.textContent = text;
    return n;
  }

  /** Builds the page: the card when the link carries one, the app block always. */
  function mount(doc) {
    doc = doc || root.document;
    var card = decodeHash(root.location ? root.location.hash : '');
    var host = doc.getElementById('card');
    if (!host) return card;

    if (!card.name && !card.number && !card.rows.length) {
      doc.body.classList.add('bare');
      return card;
    }

    var block = el('div', 'block');
    block.appendChild(el('div', 'mark'));
    if (card.photo) {
      var img = el('img', 'avatar photo');
      img.src = card.photo;
      img.alt = card.name || '';
      img.addEventListener('error', function () {
        var back = el('div', 'avatar', initials(card.name));
        img.parentNode.replaceChild(back, img);
      });
      block.appendChild(img);
    } else {
      block.appendChild(el('div', 'avatar', initials(card.name)));
    }
    block.appendChild(el('h1', 'name', card.name || '3R Phone'));
    if (card.number) block.appendChild(el('div', 'number', card.number));
    host.appendChild(block);

    var paper = el('div', 'paper');
    if (card.rows.length) {
      var grid = el('div', 'grid');
      card.rows.forEach(function (r) {
        var cell = el('a', 'cell');
        cell.href = r.href;
        cell.rel = 'noopener';
        cell.appendChild(el('div', 'label', r.label));
        cell.appendChild(el('div', 'value', r.value));
        grid.appendChild(cell);
      });
      paper.appendChild(grid);
    }
    var save = el('button', 'save', 'حفظ في الكونتاكتس');
    save.type = 'button';
    save.addEventListener('click', function () {
      var blob = new Blob([vcard(card)], { type: 'text/vcard' });
      var a = doc.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = (card.name || '3R-Phone') + '.vcf';
      doc.body.appendChild(a);
      a.click();
      doc.body.removeChild(a);
    });
    paper.appendChild(save);
    host.appendChild(paper);
    return card;
  }

  var api = { decodeHash: decodeHash, vcard: vcard, initials: initials, href: href, mount: mount };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  root.R3Card = api;
  if (root.document && root.document.addEventListener) {
    root.document.addEventListener('DOMContentLoaded', function () { mount(root.document); });
  }
})(typeof window !== 'undefined' ? window : this);
