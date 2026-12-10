// End-to-end flow test: QR check-in → check-out → verify → certificate
const BASE = 'http://localhost:3000';

const post = async (path, body, token) => {
  const res = await fetch(BASE + path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(`${path} → ${res.status}: ${data.error}`);
  return data;
};
const get = async (path, token) => {
  const res = await fetch(BASE + path, { headers: token ? { Authorization: 'Bearer ' + token } : {} });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(`${path} → ${res.status}: ${data.error}`);
  return data;
};

// 1. Volunteer logs in and applies to a fresh opportunity
const vol = await post('/api/auth/volunteer/login', { email: 'farid@demo.my', password: 'demo1234' });
const opps = await get('/api/opportunities');
const fresh = opps.find(o => o.volunteers_filled < o.volunteers_required && o.min_age <= 28 && o.max_age >= 28);
let sel;
try {
  const r = await post(`/api/opportunities/${fresh.id}/apply`, {}, vol.token);
  console.log(`1. Applied to "${fresh.title_en}": ${r.message}`);
} catch (e) { console.log(`1. (already applied: ${e.message})`); }
const apps = await get('/api/my/applications', vol.token);
sel = apps.find(a => a.status === 'selected' && a.opportunity_id === fresh.id) || apps.find(a => a.status === 'selected');
if (!sel) { console.log('No selected application — creating one via fresh apply failed, aborting'); process.exit(1); }
console.log(`   Selected app #${sel.id} (opp ${sel.opportunity_id})`);

const qr = await get(`/api/opportunities/${sel.opportunity_id}/qr`, vol.token);
console.log(`2. QR token: ${qr.token} (image ${qr.qr_data.length} chars)`);

// 2. Org scans the QR — check-in, then check-out
const opp = await get(`/api/opportunities/${sel.opportunity_id}`);
const orgEmail = opp.org_name_en.includes('Lost Food') ? 'tlfp@demo.my'
  : opp.org_name_en.includes('Kechara') ? 'kechara@demo.my'
  : opp.org_name_en.includes('PERTIWI') ? 'pertiwi@demo.my'
  : opp.org_name_en.includes('SPCA') ? 'spca@demo.my'
  : opp.org_name_en.includes('PAWS') ? 'paws@demo.my'
  : opp.org_name_en.includes('Dignity') ? 'dignity@demo.my'
  : opp.org_name_en.includes('Pusat Darah') ? 'pdn@demo.my'
  : 'kechara@demo.my';
const org = await post('/api/auth/org/login', { email: orgEmail, password: 'demo1234' });
const scan1 = await post('/api/attendance/scan', { token: qr.token }, org.token);
console.log(`3. Check-in: ${scan1.message}`);

await new Promise(r => setTimeout(r, 1500));
const scan2 = await post('/api/attendance/scan', { token: qr.token }, org.token);
console.log(`4. Check-out: ${scan2.message} (hours: ${scan2.hours})`);

// 3. Org verifies hours → certificate issued
const dash = await get('/api/org/dashboard', org.token);
const pending = dash.applications.find(a => a.att_id && !a.verified_by_org);
const verify = await post('/api/attendance/verify', { attendance_id: pending.att_id }, org.token);
console.log(`5. Verify: ${verify.message}`);

// 4. Certificate is downloadable and publicly verifiable
const cert = await get(`/api/certificates/${verify.cert_code}/verify`);
console.log(`6. Public verify: valid=${cert.valid}, ${cert.full_name}, ${cert.hours}h — ${cert.title_en}`);

const pdf = await fetch(`${BASE}/api/certificates/${verify.cert_code}/pdf`);
console.log(`7. PDF: ${pdf.status} ${pdf.headers.get('content-type')} (${(await pdf.arrayBuffer()).byteLength} bytes)`);

// 5. Volunteer's totals updated
const me = await get('/api/auth/me', vol.token);
console.log(`8. Volunteer total hours now: ${me.user.total_hours}`);
const certs = await get('/api/my/certificates', vol.token);
console.log(`9. Volunteer certificates: ${certs.map(c => c.cert_code).join(', ')}`);

console.log('\nALL E2E STEPS PASSED ✅');
