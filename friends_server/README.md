# Venom presence server

Tiny Node.js server (no dependencies, stores nothing on disk). Friend lists live on each player's phone;
this server only answers "who has a launcher open right now?". A player counts as online if their launcher
pinged in the last 45 seconds.

    node server.js          # PORT=3000 by default

Endpoints: `POST /presence {"username":"..."}`, `GET /online?names=a,b,c`.

## Deploy free on Render (works from a phone browser)

1. render.com -> New -> Blueprint -> pick this GitHub repo (it reads `render.yaml`).
2. Wait for the deploy, copy the URL (like `https://venom-friends.onrender.com`).
3. In the launcher: press and hold the "Friends" title on Home, paste the URL, OK.

Free Render services sleep after ~15 minutes without traffic; the launcher's heartbeat wakes it up
(the first request can take up to a minute).

Known limitation: no authentication, anyone can claim any username. Nothing private is stored or returned.
