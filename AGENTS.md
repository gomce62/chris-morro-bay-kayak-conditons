# AGENTS.md — Chris's Morro Bay Kayak Conditions (`chris-morro-bay-kayak-conditons`)

This file documents the architecture, `<indie-presenter>` integration, and maintenance rules for **`chris-morro-bay-kayak-conditons`**.

> **Reference Policy:** The `morro-bay-dashboards` and `indie-avatar` repositories are strictly **read-only references**. Never modify files in those repositories from this project.

---

## 1. Project Goal & Context

- **Location Focus:** Morro Bay, California (`35.3658° N, 120.8499° W`)—covering launch spots such as Morro Bay State Park Launch Ramp, Public Launch Ramp (Embarcadero), and Coleman Park.
- **Core Experience:** Live marine weather, wind, tide, 805 Webcams estuary snapshots, and 7-day paddling conditions paired with **Indie**'s interactive TV-style weather briefing.
- **Live Data Sources (No API keys required):**
  - Open-Meteo (`forecast` & `marine-api`) and NWS (`KSBP`, grid `LOX/72,119`) for air temperature, wind, precipitation, and sky conditions.
  - NOAA CO-OPS (`9412110` / `9412139`) for water temperature and tide predictions.
  - 805 Webcams Morro Bay Estuary Program snapshots (with `weserv.nl` / `wsrv.nl` fallbacks).
- **Security:** Never commit API keys, passwords, tokens, or `.env` secrets to the repository.

---

## 2. Zero-Build Architecture for GitHub Pages

- **Hosting:** Zero-build static site deployed via **GitHub Pages** from `origin/main` (`/ (root)`):
  - Live URL: `https://gomce62.github.io/chris-morro-bay-kayak-conditons/`
- **Tech Stack:** Plain HTML5 (`index.html`), Tailwind CSS (CDN), Font Awesome (CDN), Google Fonts (`Plus Jakarta Sans`), and native ES Modules (`<script type="module">`).
- **PWA & TV Assets:** Includes `manifest.webmanifest`, `sw.js`, `assets/icon-192.png`, `assets/icon-512.png`, `downloads/`, and `google-apps-script/`.
- **`.nojekyll`:** Present at the repository root so GitHub Pages serves static files directly without Jekyll processing.
- **Local Testing:** Always serve locally over HTTP (e.g., `python3 -m http.server 8080`) or HTTPS—browsers block `<script type="module">` when opened via `file://`.

---

## 3. `<indie-presenter>` Integration (`indie-avatar`)

Indie's animated broadcast stage, lip-sync, blinking, captions, and Web Speech synthesis are powered by `<indie-presenter>` from `indie-avatar`:

- **Module URL:** `https://gomce62.github.io/indie-avatar/src/indie-presenter.js`
- **Do NOT Copy Avatar Assets:** Never copy `indie-avatar` character frames (`indie_*`), background plates (`bg_*`), or `src/indie-presenter.js` into this repository. Always load them from `https://gomce62.github.io/indie-avatar/`.

### Outfit Modes & Rotation (`pickChrisIndieOutfit`)
- **After Dark (`!tide.isDaylight`):** Rotates through `['night_black', 'night_bw', 'night_cowl', 'night_burgundy', 'night_navy', 'night_teal']` using `bg_indoor_clear_night.jpg` or `bg_indoor_rainy_night.jpg`.
- **Daytime Rain (`isRaining`):** Uses `['rainy']` with `bg_morro_bay_rainy.jpg`.
- **Daytime Cool (`airTempF < 50`):** Rotates through `['cozy', 'cool_fleece', 'cool_cardi']` with `bg_morro_bay.jpg`.
- **Daytime Clear (`>= 50°F`):** Rotates through `['onepiece', 'shorts', 'skort', 'rashguard']` with `bg_morro_bay.jpg`.

---

## 4. Verification Checklist Before Pushing

1. Confirm no `indie-avatar` character frames, backgrounds, or `src/` files were copied into this repository.
2. Verify all local relative paths referenced in `index.html` and `manifest.webmanifest` exist on disk.
3. Validate all `<script>` blocks in `index.html` and `sw.js` with Node.js (`node --check` / `new Function(...)`).
