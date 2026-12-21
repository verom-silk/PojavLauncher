// Minimal friends + presence server for the launcher. No dependencies, Node 16+.
// Run:  node server.js        (PORT env var optional, default 3000)
// Data is kept in data.json next to this file.
//
// NOTE: there is no real authentication. Anyone can claim any username.
// Before a public release, add a login check (e.g. verify the Minecraft/Microsoft
// access token server-side) so people cannot impersonate each other.

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = process.env.PORT || 3000;
const DATA_FILE = path.join(__dirname, 'data.json');
const ONLINE_WINDOW_MS = 45 * 1000; // user counts as online if seen in the last 45s

// users: { lowercaseName: { name, friends: [lowercaseName], lastSeen } }
let users = {};
try { users = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8')); } catch (e) { users = {}; }

let saveTimer = null;
function save() {
  if (saveTimer) return;
  saveTimer = setTimeout(() => {
    saveTimer = null;
    fs.writeFile(DATA_FILE, JSON.stringify(users), () => {});
  }, 1000);
}

const NAME_RE = /^[A-Za-z0-9_.]{1,32}$/;

function send(res, code, obj) {
  res.writeHead(code, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify(obj));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', (c) => {
      data += c;
      if (data.length > 10000) { req.destroy(); reject(new Error('too large')); }
    });
    req.on('end', () => {
      try { resolve(data ? JSON.parse(data) : {}); } catch (e) { reject(new Error('bad json')); }
    });
  });
}

function touch(name) {
  const key = name.toLowerCase();
  if (!users[key]) users[key] = { name, friends: [], lastSeen: 0 };
  users[key].name = name;
  users[key].lastSeen = Date.now();
  save();
  return users[key];
}

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url, 'http://localhost');

    if (req.method === 'GET' && url.pathname === '/friends') {
      const name = url.searchParams.get('username') || '';
      const me = users[name.toLowerCase()];
      if (!me) return send(res, 200, []);
      const now = Date.now();
      const list = me.friends.filter((k) => users[k]).map((k) => ({
        name: users[k].name,
        online: now - users[k].lastSeen < ONLINE_WINDOW_MS,
      }));
      // online friends first, then alphabetical
      list.sort((a, b) => (b.online - a.online) || a.name.localeCompare(b.name));
      return send(res, 200, list);
    }

    if (req.method === 'POST') {
      const body = await readBody(req);
      const username = String(body.username || '');
      if (!NAME_RE.test(username)) return send(res, 400, { error: 'Invalid username' });

      if (url.pathname === '/presence') {
        touch(username);
        return send(res, 200, { ok: true });
      }

      if (url.pathname === '/friends/add') {
        const friend = String(body.friend || '');
        if (!NAME_RE.test(friend)) return send(res, 400, { error: 'Invalid friend name' });
        const me = touch(username);
        const fKey = friend.toLowerCase();
        if (fKey === username.toLowerCase()) return send(res, 400, { error: "You can't add yourself" });
        if (!users[fKey]) return send(res, 404, { error: friend + ' has not used the launcher yet' });
        if (!me.friends.includes(fKey)) me.friends.push(fKey);
        if (!users[fKey].friends.includes(username.toLowerCase())) users[fKey].friends.push(username.toLowerCase());
        save();
        return send(res, 200, { ok: true });
      }

      if (url.pathname === '/friends/remove') {
        const friend = String(body.friend || '').toLowerCase();
        const me = users[username.toLowerCase()];
        if (me) me.friends = me.friends.filter((k) => k !== friend);
        if (users[friend]) users[friend].friends = users[friend].friends.filter((k) => k !== username.toLowerCase());
        save();
        return send(res, 200, { ok: true });
      }
    }

    send(res, 404, { error: 'Not found' });
  } catch (e) {
    send(res, 400, { error: e.message });
  }
});

server.listen(PORT, () => console.log('Friends server on port ' + PORT));
