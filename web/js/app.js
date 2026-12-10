// KLVolunteers.my — shared client library
// Use the same origin the page is served from (works locally AND on Render)
const API = location.origin;

const CATS = {
  community: { emoji: '🤝', color: '#F43F5E', en: 'Community', bm: 'Komuniti' },
  environment: { emoji: '🌱', color: '#10B981', en: 'Environment', bm: 'Alam Sekitar' },
  education: { emoji: '📚', color: '#3B82F6', en: 'Education', bm: 'Pendidikan' },
  health: { emoji: '🩺', color: '#EC4899', en: 'Health', bm: 'Kesihatan' },
  animals: { emoji: '🐾', color: '#F59E0B', en: 'Animals', bm: 'Haiwan' },
  food: { emoji: '🍲', color: '#84CC16', en: 'Food Security', bm: 'Keselamatan Makanan' },
};

const I18N = {
  en: {
    browse: 'Browse Opportunities', home: 'Home', myProfile: 'My Profile', orgLogin: 'Organization',
    volunteerLogin: 'Volunteer Login', signup: 'Sign Up', searchPh: 'Search KL area or keyword…',
    all: 'All', spotsFilled: 'spots filled', slotsLeft: 'slots left', apply: 'Apply Now',
    nearestStation: 'Nearest station', date: 'Date', time: 'Time', org: 'Organization',
    volunteersRequired: 'Volunteers required', backup: 'Standby quota', ageRange: 'Age range',
    language: 'Language', accessibility: 'Accessibility', verified: 'Verified Organization',
    hours: 'hours', totalHours: 'Total verified hours', certificates: 'Certificates',
    noCerts: 'Complete a volunteer shift to earn your first certificate!',
    download: 'Download PDF', verify: 'Verify', about: 'About', impact: 'Impact',
  },
  bm: {
    browse: 'Lihat Peluang', home: 'Utama', myProfile: 'Profil Saya', orgLogin: 'Organisasi',
    volunteerLogin: 'Log Masuk Sukarelawan', signup: 'Daftar', searchPh: 'Cari kawasan KL atau kata kunci…',
    all: 'Semua', spotsFilled: 'tempat diisi', slotsLeft: 'tempat lagi', apply: 'Mohor Sekarang',
    nearestStation: 'Stesen terdekat', date: 'Tarikh', time: 'Masa', org: 'Organisasi',
    volunteersRequired: 'Sukarelawan diperlukan', backup: 'Kuota standby', ageRange: 'Julat umur',
    language: 'Bahasa', accessibility: 'Aksesibiliti', verified: 'Organisasi Tersahih',
    hours: 'jam', totalHours: 'Jumlah jam disahkan', certificates: 'Sijil',
    noCerts: 'Lengkapkan syif sukarelawan untuk sijil pertama anda!',
    download: 'Muat Turun PDF', verify: 'Sahkan', about: 'Tentang', impact: 'Impak',
  }
};

let LANG = localStorage.getItem('klv_lang') || 'en';
const t = (k) => I18N[LANG][k] || I18N.en[k] || k;
function setLang(l) { localStorage.setItem('klv_lang', l); location.reload(); }
function title(o) { return LANG === 'bm' && o.title_bm ? o.title_bm : o.title_en; }
function desc(o) { return LANG === 'bm' && o.description_bm ? o.description_bm : o.description_en; }

function getToken() { return localStorage.getItem('klv_token'); }
function setSession(token, user, role) {
  localStorage.setItem('klv_token', token);
  localStorage.setItem('klv_user', JSON.stringify(user));
  localStorage.setItem('klv_role', role);
}
function clearSession() { localStorage.removeItem('klv_token'); localStorage.removeItem('klv_user'); localStorage.removeItem('klv_role'); }
function currentUser() { try { return JSON.parse(localStorage.getItem('klv_user')); } catch { return null; } }
function currentRole() { return localStorage.getItem('klv_role'); }

async function api(path, opts = {}) {
  const headers = { 'Content-Type': 'application/json' };
  const tok = getToken();
  if (tok) headers.Authorization = 'Bearer ' + tok;
  const res = await fetch(API + path, { ...opts, headers });
  const data = await res.json().catch(() => ({}));

  // Any 401 means the session is expired/invalid: log the user out and send
  // them to the login page (with a way back) instead of showing broken pages.
  if (res.status === 401 && tok) {
    clearSession();
    if (!location.pathname.endsWith('login.html')) {
      const next = encodeURIComponent(location.pathname.split('/').pop() + location.search);
      location.href = 'login.html?next=' + next + '&expired=1';
      return new Promise(() => {}); // halt the calling code; redirect is in flight
    }
  }

  if (!res.ok) throw new Error(data.error || res.statusText);
  return data;
}

function esc(s) { return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])); }

function fmtDate(d) { return new Date(d + 'T00:00').toLocaleDateString(LANG === 'bm' ? 'ms-MY' : 'en-GB', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' }); }
function fmtTime(tm) { return tm; }

function fillPct(o) { return o.volunteers_required ? Math.round(100 * o.volunteers_filled / o.volunteers_required) : 0; }

// Location tracking: resolve user position once, cache it, annotate opportunities with distance
function haversineKm(lat1, lng1, lat2, lng2) {
  const R = 6371, dLat = (lat2 - lat1) * Math.PI / 180, dLng = (lng2 - lng1) * Math.PI / 180;
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) * Math.sin(dLng / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}
const KLV_POS_KEY = 'klv_pos';
function getSavedPos() { try { return JSON.parse(localStorage.getItem(KLV_POS_KEY)); } catch { return null; } }
function requestPos() {
  const saved = getSavedPos();
  if (saved) return Promise.resolve(saved);
  if (!navigator.geolocation) return Promise.reject(new Error('Geolocation not supported by this browser'));
  return new Promise((resolve, reject) =>
    navigator.geolocation.getCurrentPosition(pos => {
      const p = { lat: pos.coords.latitude, lng: pos.coords.longitude, at: Date.now() };
      localStorage.setItem(KLV_POS_KEY, JSON.stringify(p));
      resolve(p);
    }, err => reject(new Error(err.message)), { enableHighAccuracy: false, timeout: 10000 }));
}
function annotateDistance(list, pos) {
  return list.map(o => ({ ...o, _dist: haversineKm(pos.lat, pos.lng, o.lat, o.lng) }));
}

function oppCard(o) {
  const c = CATS[o.category] || CATS.community;
  const left = Math.max(0, o.volunteers_required - o.volunteers_filled);
  return `
  <a class="card" href="opportunity.html?id=${o.id}">
    <div class="card-head" style="background:${c.color}18;">
      <span>${o.org_emoji || c.emoji}</span>
      <span class="cat-pill" style="background:${c.color};">${c.emoji} ${c[LANG]}</span>
    </div>
    <div class="card-body">
      <div class="card-title">${esc(title(o))}</div>
      <div class="card-meta">📍 ${esc(o.area)} · ${esc(o.org_name_en || '')} ${o.org_verified ? '✅' : ''}</div>
      <div class="card-meta">📅 ${fmtDate(o.start_date)} · ${o.start_time}–${o.end_time}</div>
      ${o.nearest_station ? `<div class="card-meta">🚈 ${esc(o.nearest_station)}</div>` : ''}
      ${o._dist != null ? `<div class="card-meta" style="color:#6D28D9;font-weight:600;">📍 ${o._dist.toFixed(1)} km from you</div>` : ''}
      <div class="access-badges">
        ${o.wheelchair_accessible ? '<span class="badge wc">♿ Wheelchair access</span>' : ''}
        ${o.family_friendly ? '<span class="badge">👨‍👩‍👧 Family-friendly</span>' : ''}
        ${o.virtual_event ? '<span class="badge">💻 Virtual</span>' : ''}
      </div>
      <div class="progress-wrap">
        <div class="progress"><div class="fill" style="width:${fillPct(o)}%;"></div></div>
        <div class="progress-label"><span>${fillPct(o)}% ${t('spotsFilled')}</span><span>${left} ${t('slotsLeft')}</span></div>
      </div>
    </div>
  </a>`;
}

function navbar(active) {
  const user = currentUser(), role = currentRole();
  const links = [
    ['index.html', 'home'],
    ['browse.html', 'browse'],
    ['verify.html', 'verify'],
    ['about.html', 'about'],
  ];
  const el = document.getElementById('navbar');
  if (el) el.innerHTML = `
  <nav class="navbar"><div class="nav-inner">
    <a class="brand" href="index.html">
      <img src="img/logo.svg" alt="KLVolunteers logo" style="width:30px;height:30px;border-radius:7px;">
      <span>KLVolunteers<span style="color:var(--muted);font-weight:500">.my</span></span>
    </a>
    <div class="nav-links">
      ${links.map(([href, key]) => `<a href="${href}" class="${active === key ? 'active' : ''}">${t(key)}</a>`).join('')}
      <button class="lang-toggle" onclick="setLang('${LANG === 'en' ? 'bm' : 'en'}')">${LANG === 'en' ? '🇲🇾 BM' : '🇬🇧 EN'}</button>
      ${user
        ? (role === 'org'
          ? `<a href="org.html" class="btn btn-primary" style="padding:8px 16px;">${esc(user.name_en)}</a>`
          : `<a href="profile.html" class="btn btn-primary" style="padding:8px 16px;">${esc(user.full_name?.split(' ')[0])}</a>`)
          : `<a href="login.html" class="btn btn-ghost" style="padding:8px 16px;">${t('volunteerLogin')}</a>
             <a href="signup.html" class="btn btn-primary" style="padding:8px 16px;">${t('signup')}</a>`}
    </div>
  </div></nav>`;
}
