// Venom Launcher presence server. No dependencies, Node 16+.   node server.js   (PORT env var optional)
//
// It stores NOTHING on disk. Friend lists live on each player's phone. The server only remembers
// "who sent a heartbeat in the last 45 seconds", so restarts and free-tier sleeping are harmless.
//
// NOTE: there is no authentication, anyone can claim any username (fine for a friends list,
// not fine for anything secret). Nothing private is stored or returned.

const http = require('http');

const PORT = process.env.PORT || 3000;
const ONLINE_WINDOW_MS = 45 * 1000;
const NAME_RE = /^[A-Za-z0-9_.]{1,32}$/;

const lastSeen = new Map(); // lowercase name -> timestamp
const playing = new Map();  // lowercase name -> server address they are on (only while online)
const invites = new Map();  // lowercase name -> [{from, server, ts}] (kept 10 minutes, handed out once)
const SERVER_RE = /^[A-Za-z0-9_.\-:\[\]]{1,100}$/;

setInterval(() => {
  const cutoff = Date.now() - 10 * 60 * 1000;
  for (const [k, t] of lastSeen) if (t < cutoff) lastSeen.delete(k);
}, 60 * 1000).unref();

function send(res, code, obj) {
  res.writeHead(code, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify(obj));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', (c) => {
      data += c;
      if (data.length > 2000) { req.destroy(); reject(new Error('too large')); }
    });
    req.on('end', () => {
      try { resolve(data ? JSON.parse(data) : {}); } catch (e) { reject(new Error('bad json')); }
    });
  });
}

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url, 'http://localhost');

    if (req.method === 'GET' && url.pathname === '/') return send(res, 200, { ok: true, name: 'venom-presence' });

    if (req.method === 'GET' && url.pathname === '/online') {
      const names = (url.searchParams.get('names') || '').split(',').filter((n) => NAME_RE.test(n)).slice(0, 200);
      const now = Date.now();
      return send(res, 200, names.filter((n) => now - (lastSeen.get(n.toLowerCase()) || 0) < ONLINE_WINDOW_MS));
    }

    if (req.method === 'GET' && url.pathname === '/status') {
      const names = (url.searchParams.get('names') || '').split(',').filter((n) => NAME_RE.test(n)).slice(0, 200);
      const now = Date.now();
      return send(res, 200, names.map((n) => {
        const k = n.toLowerCase();
        const online = now - (lastSeen.get(k) || 0) < ONLINE_WINDOW_MS;
        return { name: n, online, server: online ? (playing.get(k) || '') : '' };
      }));
    }

    if (req.method === 'POST' && url.pathname === '/presence') {
      const body = await readBody(req);
      const username = String(body.username || '');
      if (!NAME_RE.test(username)) return send(res, 400, { error: 'Invalid username' });
      const k = username.toLowerCase();
      lastSeen.set(k, Date.now());
      const srv = String(body.server || '');
      if (srv && SERVER_RE.test(srv)) playing.set(k, srv); else playing.delete(k);
      return send(res, 200, { ok: true });
    }

    if (req.method === 'POST' && url.pathname === '/invite') {
      const body = await readBody(req);
      const from = String(body.from || ''), to = String(body.to || ''), srv = String(body.server || '');
      if (!NAME_RE.test(from) || !NAME_RE.test(to)) return send(res, 400, { error: 'Invalid username' });
      if (!SERVER_RE.test(srv)) return send(res, 400, { error: 'Invalid server address' });
      const k = to.toLowerCase();
      const list = (invites.get(k) || []).filter((i) => Date.now() - i.ts < 10 * 60 * 1000).slice(-9);
      list.push({ from, server: srv, ts: Date.now() });
      invites.set(k, list);
      return send(res, 200, { ok: true });
    }

    if (req.method === 'GET' && url.pathname === '/invites') {
      const user = url.searchParams.get('user') || '';
      if (!NAME_RE.test(user)) return send(res, 400, { error: 'Invalid username' });
      const k = user.toLowerCase();
      const list = (invites.get(k) || []).filter((i) => Date.now() - i.ts < 10 * 60 * 1000);
      invites.delete(k);
      return send(res, 200, list);
    }

    send(res, 404, { error: 'Not found' });
  } catch (e) {
    send(res, 400, { error: e.message });
  }
});

server.listen(PORT, () => console.log('Presence server on port ' + PORT));
