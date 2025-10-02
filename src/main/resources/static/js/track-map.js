/*
 * Self-contained SVG plotter for GPS tracks.
 *
 * The legacy app embedded a Google Maps key in every page. This draws the same
 * information with no third-party script and no API key: positions are projected
 * with a simple equirectangular transform (fine at the scale of one city or one
 * day's driving) and fitted to the element's viewBox. Each point still links out
 * to a real map for street-level context.
 */
(function () {
  'use strict';

  var NS = 'http://www.w3.org/2000/svg';

  function el(name, attrs) {
    var node = document.createElementNS(NS, name);
    Object.keys(attrs || {}).forEach(function (k) { node.setAttribute(k, attrs[k]); });
    return node;
  }

  /** Projects lat/lng onto a 0..1 square, preserving aspect ratio at this latitude. */
  function project(points) {
    var lats = points.map(function (p) { return p.lat; });
    var lngs = points.map(function (p) { return p.lng; });
    var minLat = Math.min.apply(null, lats), maxLat = Math.max.apply(null, lats);
    var minLng = Math.min.apply(null, lngs), maxLng = Math.max.apply(null, lngs);

    var midLat = (minLat + maxLat) / 2;
    var kx = Math.cos(midLat * Math.PI / 180);

    var spanX = Math.max((maxLng - minLng) * kx, 1e-6);
    var spanY = Math.max(maxLat - minLat, 1e-6);
    var span = Math.max(spanX, spanY) * 1.25;          // square box with breathing room

    var cx = (minLng + maxLng) / 2, cy = (minLat + maxLat) / 2;

    return points.map(function (p) {
      return {
        x: 0.5 + ((p.lng - cx) * kx) / span,
        y: 0.5 - (p.lat - cy) / span,
        data: p
      };
    });
  }

  function grid(svg, size) {
    for (var i = 1; i < 6; i++) {
      var o = (size / 6) * i;
      svg.appendChild(el('line', { x1: o, y1: 0, x2: o, y2: size, class: 'track-grid' }));
      svg.appendChild(el('line', { x1: 0, y1: o, x2: size, y2: o, class: 'track-grid' }));
    }
  }

  function draw(container) {
    var points;
    try {
      points = JSON.parse(container.getAttribute('data-points') || '[]');
    } catch (e) {
      points = [];
    }
    if (!points.length) return;

    var SIZE = 1000;
    var mode = container.getAttribute('data-mode') || 'markers';
    var svg = el('svg', {
      viewBox: '0 0 ' + SIZE + ' ' + SIZE,
      class: 'h-full w-full',
      role: 'img',
      'aria-label': mode === 'path' ? 'Route travelled' : 'Latest vehicle positions'
    });
    grid(svg, SIZE);

    var placed = project(points).map(function (p) {
      return { x: p.x * SIZE, y: p.y * SIZE, data: p.data };
    });

    if (mode === 'path' && placed.length > 1) {
      svg.appendChild(el('polyline', {
        points: placed.map(function (p) { return p.x + ',' + p.y; }).join(' '),
        class: 'track-path'
      }));
      [[placed[0], 'track-start', 'Start'], [placed[placed.length - 1], 'track-end', 'End']]
        .forEach(function (pair) {
          svg.appendChild(el('circle', { cx: pair[0].x, cy: pair[0].y, r: 14, class: pair[1] }));
          var t = el('text', { x: pair[0].x, y: pair[0].y - 24, class: 'track-label' });
          t.textContent = pair[2];
          svg.appendChild(t);
        });
    } else {
      placed.forEach(function (p) {
        var g = el('g', { class: 'track-marker' });
        g.appendChild(el('circle', { cx: p.x, cy: p.y, r: 20, class: 'track-halo' }));
        g.appendChild(el('circle', { cx: p.x, cy: p.y, r: 9, class: 'track-dot' }));
        var t = el('text', { x: p.x, y: p.y - 26, class: 'track-label' });
        t.textContent = p.data.registration || '';
        g.appendChild(t);
        var title = el('title', {});
        title.textContent = (p.data.registration || '') + ' — ' +
          Number(p.data.lat).toFixed(5) + ', ' + Number(p.data.lng).toFixed(5);
        g.appendChild(title);
        svg.appendChild(g);
      });
    }

    container.innerHTML = '';
    container.appendChild(svg);
  }

  document.querySelectorAll('[data-track-map]').forEach(draw);

  /* Live view: refresh positions in the background. */
  var live = document.querySelector('[data-track-map][data-live-url]');
  if (live) {
    setInterval(function () {
      fetch(live.getAttribute('data-live-url'), { headers: { Accept: 'application/json' } })
        .then(function (r) { return r.ok ? r.json() : null; })
        .then(function (rows) {
          if (!rows || !rows.length) return;
          live.setAttribute('data-points', JSON.stringify(rows));
          draw(live);
          var stamp = document.querySelector('[data-live-stamp]');
          if (stamp) stamp.textContent = new Date().toLocaleTimeString();
        })
        .catch(function () { /* transient network error; try again next tick */ });
    }, 30000);
  }
})();
