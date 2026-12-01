const state = {
  token: localStorage.getItem('th_token') || '',
  username: localStorage.getItem('th_user') || '',
  role: localStorage.getItem('th_role') || '',
  eventsCache: []
};

/* API (same origin, so it works on localhost, LAN IP and ngrok) */
async function api(path, { method = 'GET', body, token = state.token } = {}) {
  const headers = { 'Content-Type': 'application/json', 'ngrok-skip-browser-warning': 'true' };
  if (token) headers.Authorization = 'Bearer ' + token;
  const res = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch (e) { /* not JSON */ }
  if (!res.ok) {
    if (res.status === 401 && token === state.token && state.token && !path.startsWith('/api/auth/')) {
      logout('Session expired or token rejected - please log in again.');
    }
    const err = new Error((data && data.message) || ('HTTP ' + res.status));
    err.status = res.status;
    throw err;
  }
  return data;
}

function showAlert(msg, isError = true) {
  const el = document.getElementById('alertBox');
  el.textContent = msg;
  el.className = 'alert ' + (isError ? 'alert-error' : 'alert-info');
  el.classList.remove('hidden');
}

function clearAlert() {
  document.getElementById('alertBox').classList.add('hidden');
}

function switchAuthTab(tab) {
  document.getElementById('tabLogin').classList.toggle('active', tab === 'login');
  document.getElementById('tabRegister').classList.toggle('active', tab === 'register');
  document.getElementById('loginForm').classList.toggle('hidden', tab !== 'login');
  document.getElementById('registerForm').classList.toggle('hidden', tab !== 'register');
  clearAlert();
}

function fillDemo(u, p) {
  document.getElementById('loginUsername').value = u;
  document.getElementById('loginPassword').value = p;
}

function setSession(data) {
  state.token = data.token;
  state.username = data.username;
  state.role = data.role;
  localStorage.setItem('th_token', state.token);
  localStorage.setItem('th_user', state.username);
  localStorage.setItem('th_role', state.role);
  renderShell();
  loadEvents();
}

function logout(msg) {
  state.token = '';
  state.username = '';
  state.role = '';
  localStorage.removeItem('th_token');
  localStorage.removeItem('th_user');
  localStorage.removeItem('th_role');
  renderShell();
  if (msg) showAlert(msg, true);
}

function renderShell() {
  const loggedIn = Boolean(state.token);
  document.getElementById('authSection').classList.toggle('hidden', loggedIn);
  document.getElementById('appSection').classList.toggle('hidden', !loggedIn);
  document.getElementById('userBadge').classList.toggle('hidden', !loggedIn);
  if (loggedIn) {
    document.getElementById('userMeta').textContent = `${state.username} · ${state.role}`;
    document.getElementById('newEventBtn').classList.toggle('hidden', !['ADMIN', 'ORGANIZER'].includes(state.role));
    document.getElementById('navAdmin').classList.toggle('hidden', state.role !== 'ADMIN');
    document.getElementById('jwtInput').value = state.token;
    decodeJwtBox();
  }
}

async function login() {
  clearAlert();
  try {
    const data = await api('/api/auth/login', {
      method: 'POST',
      token: null,
      body: {
        username: document.getElementById('loginUsername').value.trim(),
        password: document.getElementById('loginPassword').value
      }
    });
    setSession(data);
  } catch (e) { showAlert(e.message); }
}

async function registerCustomer() {
  clearAlert();
  try {
    const data = await api('/api/auth/register', {
      method: 'POST',
      token: null,
      body: {
        username: document.getElementById('regUsername').value.trim(),
        fullName: document.getElementById('regFullName').value.trim(),
        password: document.getElementById('regPassword').value,
        role: 'CUSTOMER'
      }
    });
    setSession(data);
  } catch (e) { showAlert(e.message); }
}

function switchView(view) {
  ['events', 'reservations', 'admin', 'jwt'].forEach(v => {
    document.getElementById('view' + v[0].toUpperCase() + v.slice(1)).classList.toggle('hidden', v !== view);
    document.getElementById('nav' + v[0].toUpperCase() + v.slice(1)).classList.toggle('active', v === view);
  });
  if (view === 'events') loadEvents();
  if (view === 'reservations') loadReservations();
  if (view === 'admin') loadAdmin();
}

async function loadEvents() {
  clearAlert();
  const kw = encodeURIComponent(document.getElementById('searchKeyword').value || '');
  try {
    const events = await api(`/api/events?keyword=${kw}`);
    state.eventsCache = events;
    const grid = document.getElementById('eventsGrid');
    grid.innerHTML = events.map(ev => {
      const booked = ev.totalSeats - ev.availableSeats;
      const pct = ev.totalSeats ? Math.round((booked / ev.totalSeats) * 100) : 0;
      const canEdit = state.role === 'ADMIN' || (state.role === 'ORGANIZER' && ev.organizerUsername === state.username);
      const canBook = state.role === 'CUSTOMER';
      return `
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:start;gap:0.5rem">
            <strong>${ev.title}</strong>
            <span class="badge-ok">${ev.availableSeats} available</span>
          </div>
          <div class="muted">${ev.venue || ''}</div>
          <div class="muted">Organizer: ${ev.organizerUsername}</div>
          <p>${ev.description || ''}</p>
          <div class="meter"><div style="width:${pct}%"></div></div>
          <div style="display:flex;justify-content:space-between;font-size:0.9rem">
            <span>${booked}/${ev.totalSeats} booked</span>
            <strong>Rs. ${Number(ev.price).toFixed(2)}</strong>
          </div>
          <div class="row-gap">
            ${canBook ? `
              <input id="bookSeats_${ev.id}" type="number" min="1" max="10" value="2" style="width:72px" />
              <button class="btn btn-primary btn-sm" onclick="bookEvent('${ev.id}')">Book</button>
            ` : ''}
            ${canEdit ? `<button class="btn btn-outline btn-sm" onclick="openEventModal('${ev.id}')">Edit</button>` : ''}
            ${state.role === 'ADMIN' ? `<button class="btn btn-danger btn-sm" onclick="deleteEvent('${ev.id}')">Delete</button>` : ''}
          </div>
        </div>`;
    }).join('');
  } catch (e) { showAlert(e.message); }
}

function openEventModal(id) {
  document.getElementById('eventModal').classList.remove('hidden');
  if (!id) {
    document.getElementById('eventModalTitle').textContent = 'New Event';
    document.getElementById('eventId').value = '';
    document.getElementById('eventTitle').value = '';
    document.getElementById('eventVenue').value = 'Main Hall';
    document.getElementById('eventDesc').value = 'Live concert';
    document.getElementById('eventSeats').value = '20';
    document.getElementById('eventPrice').value = '2000';
    return;
  }
  const ev = state.eventsCache.find(x => x.id === id);
  document.getElementById('eventModalTitle').textContent = 'Edit Event';
  document.getElementById('eventId').value = ev.id;
  document.getElementById('eventTitle').value = ev.title;
  document.getElementById('eventVenue').value = ev.venue || '';
  document.getElementById('eventDesc').value = ev.description || '';
  document.getElementById('eventSeats').value = ev.totalSeats;
  document.getElementById('eventPrice').value = ev.price;
}

function closeEventModal() {
  document.getElementById('eventModal').classList.add('hidden');
}

async function saveEvent() {
  clearAlert();
  const id = document.getElementById('eventId').value;
  const body = {
    title: document.getElementById('eventTitle').value.trim(),
    venue: document.getElementById('eventVenue').value.trim(),
    description: document.getElementById('eventDesc').value.trim(),
    eventDate: document.getElementById('eventDate').value,
    totalSeats: Number(document.getElementById('eventSeats').value),
    price: Number(document.getElementById('eventPrice').value)
  };
  try {
    if (id) await api(`/api/events/${id}`, { method: 'PUT', body });
    else await api('/api/events', { method: 'POST', body });
    closeEventModal();
    loadEvents();
    showAlert('Event saved successfully.', false);
  } catch (e) { closeEventModal(); showAlert(e.message); }
}

async function deleteEvent(id) {
  clearAlert();
  try {
    await api(`/api/events/${id}`, { method: 'DELETE' });
    loadEvents();
    showAlert('Event deleted.', false);
  } catch (e) { showAlert(e.message); }
}

async function bookEvent(eventId) {
  clearAlert();
  const seats = Number(document.getElementById(`bookSeats_${eventId}`).value);
  try {
    await api('/api/reservations', { method: 'POST', body: { eventId, seats } });
    loadEvents();
    showAlert(`Booked ${seats} seat(s)!`, false);
  } catch (e) { showAlert(e.message); }
}

async function loadReservations() {
  clearAlert();
  const path = state.role === 'CUSTOMER' ? '/api/reservations/my' : '/api/reservations';
  try {
    const list = await api(path);
    const box = document.getElementById('reservationsList');
    box.innerHTML = list.map(r => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem">
          <div>
            <strong>${r.eventTitle}</strong> <span class="muted">(${r.username})</span>
            <div class="muted">Status: ${r.status} · Seats: ${r.seats} · Total: Rs. ${Number(r.totalAmount || 0).toFixed(2)}</div>
          </div>
          ${r.status === 'CONFIRMED' ? `
            <div class="row-gap" style="margin-top:0">
              <input id="updSeats_${r.id}" type="number" min="1" max="10" value="${r.seats}" style="width:70px" />
              <button class="btn btn-outline btn-sm" onclick="updateSeats('${r.id}')">Update Seats</button>
              <button class="btn btn-danger btn-sm" onclick="cancelReservation('${r.id}')">Cancel</button>
            </div>` : ''}
        </div>
      </div>`).join('') || '<div class="card muted">No reservations found.</div>';
  } catch (e) { showAlert(e.message); }
}

async function updateSeats(id) {
  clearAlert();
  const seats = Number(document.getElementById(`updSeats_${id}`).value);
  try {
    await api(`/api/reservations/${id}`, { method: 'PUT', body: { seats } });
    loadReservations();
    showAlert('Seats updated.', false);
  } catch (e) { showAlert(e.message); }
}

async function cancelReservation(id) {
  clearAlert();
  try {
    await api(`/api/reservations/${id}`, { method: 'DELETE' });
    loadReservations();
    showAlert('Reservation cancelled and seats released.', false);
  } catch (e) { showAlert(e.message); }
}

async function loadAdmin() {
  clearAlert();
  try {
    const [stats, users] = await Promise.all([api('/api/admin/stats'), api('/api/admin/users')]);
    document.getElementById('statsCards').innerHTML = `
      <div class="card"><div class="muted">Users</div><strong>${stats.usersCount}</strong></div>
      <div class="card"><div class="muted">Events</div><strong>${stats.eventsCount}</strong></div>
      <div class="card"><div class="muted">Tickets Sold</div><strong>${stats.ticketsSold}</strong></div>
      <div class="card"><div class="muted">Revenue</div><strong>Rs. ${Number(stats.revenue).toFixed(2)}</strong></div>`;
    document.getElementById('usersList').innerHTML = users.map(u => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem">
          <div><strong>${u.username}</strong> (${u.role}) — <span id="fname_${u.id}">${u.fullName}</span></div>
          <div class="row-gap" style="margin-top:0">
            <input id="editName_${u.id}" type="text" value="${u.fullName}" style="width:160px" />
            <button class="btn btn-outline btn-sm" onclick="editUser('${u.id}')">Save Name</button>
            <button class="btn btn-danger btn-sm" onclick="deleteUser('${u.id}')">Delete</button>
          </div>
        </div>
      </div>`).join('');
  } catch (e) { showAlert(e.message); }
}

async function editUser(id) {
  clearAlert();
  const fullName = document.getElementById(`editName_${id}`).value.trim();
  try {
    await api(`/api/admin/users/${id}`, { method: 'PUT', body: { fullName } });
    loadAdmin();
    showAlert('User updated.', false);
  } catch (e) { showAlert(e.message); }
}

async function deleteUser(id) {
  clearAlert();
  try {
    await api(`/api/admin/users/${id}`, { method: 'DELETE' });
    loadAdmin();
    showAlert('User deleted.', false);
  } catch (e) { showAlert(e.message); }
}

function decodeJwtBox() {
  const tok = document.getElementById('jwtInput').value.trim();
  const parts = tok.split('.');
  if (parts.length !== 3) {
    document.getElementById('jwtDecoded').textContent = 'Invalid JWT format';
    return;
  }
  try {
    const header = JSON.parse(atob(parts[0].replace(/-/g, '+').replace(/_/g, '/')));
    const payload = JSON.parse(atob(parts[1].replace(/-/g, '+').replace(/_/g, '/')));
    document.getElementById('jwtDecoded').textContent = JSON.stringify({ header, payload }, null, 2);
  } catch (e) {
    document.getElementById('jwtDecoded').textContent = 'Could not decode base64 parts';
  }
}

function tamperJwtBox() {
  const tok = document.getElementById('jwtInput').value.trim();
  const parts = tok.split('.');
  if (parts.length !== 3) return;
  try {
    const payload = JSON.parse(atob(parts[1].replace(/-/g, '+').replace(/_/g, '/')));
    payload.role = 'ADMIN';
    parts[1] = btoa(JSON.stringify(payload)).replace(/=/g, '').replace(/\+/g, '-').replace(/\//g, '_');
    document.getElementById('jwtInput').value = parts.join('.');
    decodeJwtBox();
  } catch (e) { showAlert('Unable to tamper token'); }
}

async function testJwtWithApi() {
  clearAlert();
  const customTok = document.getElementById('jwtInput').value.trim();
  try {
    const res = await api('/api/events', { token: customTok });
    showAlert(`Token accepted! Returned ${res.length} event(s).`, false);
  } catch (e) {
    showAlert(`Server rejected token: ${e.message}`);
  }
}

renderShell();
if (state.token) loadEvents();
