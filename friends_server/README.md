# Friends server

Tiny Node.js server (no dependencies) for the launcher's friends list and online status.

    node server.js          # PORT=3000 by default

Deploy it anywhere that runs Node (Render, Railway, a VPS), then put its https URL in
`app_pojavlauncher/src/main/res/values/strings.xml` -> `friends_server_url`.

Endpoints: POST /presence, GET /friends?username=, POST /friends/add, POST /friends/remove.
A user counts as online if the launcher pinged in the last 45 seconds.

Known limitation: no authentication, anyone can claim any username. Add token
verification before a public release.
