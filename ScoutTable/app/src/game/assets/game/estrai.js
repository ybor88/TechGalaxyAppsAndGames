// ScoutTable Game — legge dalla pagina aperta (FBref o Proballers) le tabelle che l'utente sta vedendo. © Roberto Di Flumeri
(function () {
  var pulisci = function (s) { return (s || '').replace(/[\u00a0\u200b]/g, ' ').replace(/\s+/g, ' ').trim(); };
  function tabella(t) {
    var teste = [], righe = [], hr = t.tHead ? t.tHead.rows : [], ult = hr.length ? hr[hr.length - 1] : null;
    if (ult) for (var i = 0; i < ult.cells.length; i++) { var h = ult.cells[i]; for (var k = 0; k < (h.colSpan || 1); k++) teste.push(h.getAttribute('data-stat') || pulisci(h.textContent)); }
    var corpo = []; for (var b = 0; b < t.tBodies.length; b++) corpo = corpo.concat([].slice.call(t.tBodies[b].rows));
    if (t.tFoot) corpo = corpo.concat([].slice.call(t.tFoot.rows));
    if (!teste.length && corpo.length) { teste = [].map.call(corpo[0].cells, function (c) { return pulisci(c.textContent); }); corpo = corpo.slice(1); }
    corpo.slice(0, 90).forEach(function (r) {
      if (/thead|spacer/.test(r.className)) return;
      var o = {}, c = r.cells; for (var j = 0; j < c.length; j++) { var n = c[j].getAttribute('data-stat') || teste[j] || 'c' + j; if (n in o) n += '_' + j; o[n] = pulisci(c[j].textContent); }
      var a = r.querySelector('a[href*="/player"]'); if (a) { o._link = a.getAttribute('href'); o._nome = pulisci(a.textContent) || pulisci(a.getAttribute('title')); }
      if (Object.keys(o).length > 2) righe.push(o);
    });
    return { id: t.id || '', titolo: pulisci((t.caption && t.caption.textContent) || t.getAttribute('aria-label') || ''), teste: teste, righe: righe };
  }
  var tt = [].slice.call(document.querySelectorAll('table'));
  // alcune tabelle di FBref sono dentro commenti HTML
  var w = document.createTreeWalker(document.body, NodeFilter.SHOW_COMMENT), n; while ((n = w.nextNode())) if (n.nodeValue.indexOf('<table') >= 0 && n.nodeValue.length < 2e6) { var d = new DOMParser().parseFromString(n.nodeValue, 'text/html'); tt = tt.concat([].slice.call(d.querySelectorAll('table'))); }
  var im = document.querySelector('img.teamlogo, .media-item.logo img, .home-team__content__header img, [class*="team"] img[src*="team"], img[src*="/teams/"], img[src*="team-logo"]');
  return JSON.stringify({ url: location.href, titolo: document.title, h1: pulisci((document.querySelector('h1') || {}).textContent), logo: im ? im.src : '', accesso: /after sign-in|verified email address to access/i.test(document.body.textContent), tabelle: tt.map(tabella).filter(function (t) { return t.righe.length > 4; }).slice(0, 14) });
})();
