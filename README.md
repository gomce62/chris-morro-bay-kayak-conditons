# Morro Bay Kayak Forecast & Conditions

A static web dashboard for checking kayaking conditions, tide-aligned launch strategies, live estuary webcam snapshots, and 7-day paddling windows in Morro Bay, CA, featuring **Indie**'s animated broadcast weather briefing.

- **Live Site (GitHub Pages):** `https://gomce62.github.io/chris-morro-bay-kayak-conditons/`
- **Architecture:** Zero-build static HTML5, Tailwind CSS (CDN), and vanilla ES Modules.
- **Avatar Integration:** Uses `<indie-presenter>` loaded directly from [`https://gomce62.github.io/indie-avatar/src/indie-presenter.js`](https://gomce62.github.io/indie-avatar/src/indie-presenter.js) (no duplicated avatar or background assets).

## Local Development

Because the page uses `<script type="module">`, serve it over HTTP rather than opening `index.html` via `file://`:

```bash
python3 -m http.server 8080
```

Then open `http://localhost:8080` in your browser.
