// Nocturne Client website: starry sky, reveal on scroll, mobile menu, latest release lookup.
(() => {
  const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Starry sky
  const c = document.getElementById('sky');
  const ctx = c.getContext('2d');
  let stars = [], w = 0, h = 0, dpr = 1;
  function resize() {
    dpr = Math.min(devicePixelRatio || 1, 2);
    w = innerWidth; h = innerHeight;
    c.width = w * dpr; c.height = h * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const n = Math.round(w * h / 5200);
    stars = Array.from({ length: n }, () => ({
      x: Math.random() * w, y: Math.random() * h, r: Math.random() * 1.1 + .25,
      a: Math.random() * .6 + .2, t: Math.random() * Math.PI * 2, s: Math.random() * .02 + .004,
      p: Math.random() * .5 + .1,
    }));
  }
  let shoot = null, last = 0;
  function frame(now) {
    ctx.clearRect(0, 0, w, h);
    const sy = scrollY;
    for (const s of stars) {
      s.t += s.s;
      const y = ((s.y - sy * s.p) % h + h) % h;
      ctx.globalAlpha = s.a * (.65 + .35 * Math.sin(s.t));
      ctx.fillStyle = '#dcdcff';
      ctx.beginPath(); ctx.arc(s.x, y, s.r, 0, 6.283); ctx.fill();
    }
    if (!shoot && now - last > 5000 && Math.random() < .01) {
      shoot = { x: Math.random() * w * .7 + w * .2, y: Math.random() * h * .35, l: 0 };
      last = now;
    }
    if (shoot) {
      shoot.l += 14;
      const k = shoot.l / 420;
      const x = shoot.x - shoot.l, y = shoot.y + shoot.l * .45;
      const g = ctx.createLinearGradient(x, y, x + 110, y - 50);
      g.addColorStop(0, 'rgba(220,220,255,.9)'); g.addColorStop(1, 'rgba(220,220,255,0)');
      ctx.globalAlpha = 1 - k; ctx.strokeStyle = g; ctx.lineWidth = 1.4;
      ctx.beginPath(); ctx.moveTo(x, y); ctx.lineTo(x + 110, y - 50); ctx.stroke();
      if (k >= 1) shoot = null;
    }
    ctx.globalAlpha = 1;
    if (!reduce) requestAnimationFrame(frame);
  }
  resize(); addEventListener('resize', resize);
  requestAnimationFrame(frame);

  // Header state
  const top = document.querySelector('.top');
  const onScroll = () => top.classList.toggle('scrolled', scrollY > 10);
  addEventListener('scroll', onScroll, { passive: true }); onScroll();

  // Mobile menu
  const toggle = document.querySelector('.menu-toggle');
  const links = document.getElementById('links');
  toggle.addEventListener('click', () => {
    const open = links.classList.toggle('open');
    toggle.setAttribute('aria-expanded', open);
  });
  links.addEventListener('click', e => {
    if (e.target.tagName === 'A') { links.classList.remove('open'); toggle.setAttribute('aria-expanded', false); }
  });

  // Reveal on scroll
  const io = new IntersectionObserver(entries => {
    for (const e of entries) if (e.isIntersecting) { e.target.classList.add('in'); io.unobserve(e.target); }
  }, { rootMargin: '0px 0px -8% 0px' });
  document.querySelectorAll('.reveal').forEach((el, i) => {
    el.style.transitionDelay = `${(i % 4) * 70}ms`;
    io.observe(el);
  });

  // Latest mod release from GitHub
  const API = 'https://api.github.com/repos/HeatzyV2/nocturne-client/releases?per_page=10';
  const isModJar = n => /^nocturne-client-[\w.+-]+\.jar$/.test(n) && !/-(sources|dev)\.jar$/.test(n);
  fetch(API, { headers: { Accept: 'application/vnd.github+json' } })
    .then(r => r.ok ? r.json() : Promise.reject(r.status))
    .then(list => {
      for (const rel of list) {
        if (rel.draft || rel.prerelease) continue;
        const jar = (rel.assets || []).find(a => isModJar(a.name));
        if (!jar) continue;
        const v = rel.tag_name.replace(/^v/, '');
        document.querySelectorAll('[data-latest-version]').forEach(el => { el.textContent = `v${v}`; });
        document.querySelectorAll('[data-latest-size]').forEach(el => { el.textContent = `${(jar.size / 1048576).toFixed(0)} Mo`; });
        document.querySelectorAll('.dl [data-latest-link]').forEach(el => { el.href = jar.browser_download_url; });
        return;
      }
    })
    .catch(() => {});
})();
