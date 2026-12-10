# Publishing Guide — KLVolunteers.my

Three levels: (A) free website hosting tonight, (B) installable phone app today (PWA), (C) real App Store / Play Store later. Each step lists exactly what **you** need to do — everything else is already done in the codebase.

---

## A. Publish the website (free, ~15 minutes)

**Option 1 — Render.com (recommended for tonight)**

1. Create a free account at render.com (sign up with GitHub).
2. Push this project to a GitHub repository:
   - Create repo on github.com → `git init` → `git add .` → `git commit -m "KLVolunteers hackathon"` → `git remote add origin <your repo URL>` → `git push`
   - Add a `.gitignore` with `backend/classes/`, `data/`, `node_modules/` so build output isn't committed.
3. Render dashboard → **New → Web Service** → connect your repo:
   - **Build command:** `javac -encoding UTF-8 -d backend/classes backend/java/klvolunteers/*.java`
   - **Start command:** `java -cp backend/classes klvolunteers.Server`
   - **Important:** Render's free Java environment needs a JDK — set environment variable `JAVA_VERSION` or use their Java runtime; if javac is missing, use the Docker option below.
4. You get a live URL like `https://klvolunteers.onrender.com` — that's your submission link.

**Option 2 — Docker (works anywhere: Render, Railway, Fly.io)**

Create a `Dockerfile` in the project root:

```dockerfile
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY backend/java/ /app/backend/java/
COPY web/ /app/web/
RUN javac -encoding UTF-8 -d backend/classes backend/java/klvolunteers/*.java
EXPOSE 3000
CMD ["java", "-cp", "backend/classes", "klvolunteers.Server"]
```

Then deploy to any container platform. The server binds port 3000 (set `PORT` handling if the platform requires another port — the constant is in `Server.java`).

> Note: Render free tier sleeps after 15 min idle — the first request after sleep takes ~30 s. Fine for judging; mention it or use Railway's trial for always-on.

---

## B. Phone "app" today — PWA (no store, fully legit)

Already built in: `manifest.json` + SVG icon + theme colors.

1. Host the site (section A).
2. On Android: open the site in Chrome → menu ⋮ → **"Install app"** / "Add to Home screen" → it gets its own icon, splash screen and opens full-screen like a native app.
3. On iOS Safari: Share → **"Add to Home Screen"**.
4. This is a legitimate distribution channel used by major platforms — demo this in your video ("installable in one tap, no download store needed").

*Optional polish before the demo:* add a service worker (`sw.js` with a simple cache-first strategy) so the app opens even offline. ~30 lines of boilerplate; ask and I'll add it.

---

## C. Real App Store / Google Play (after the hackathon)

### Google Play Store — USD 25 one-time
1. Sign up at play.google.com/console (18+, government ID + a small identity-verification step).
2. Wrap the web app in a native Android shell:
   - Easiest: **Capacitor** (`npm i @capacitor/core @capacitor/cli` → `npx cap init` → point it at your hosted URL or bundle the web folder → `npx cap add android` → open in Android Studio → build signed AAB).
   - Or a Trusted Web Activity (TWA) via **Bubblewrap** (`npx @bubblewrap/cli init --manifest https://your-site/manifest.json`).
3. Create the store listing (icon, screenshots, description), upload the AAB, submit for review.
   - First-time reviews typically take **1–7 days** — this is why it's a post-hackathon step, not tonight's.

### Apple App Store — USD 99/year
1. Enroll at developer.apple.com (18+, ID verification).
2. Capacitor (same code as Android) → `npx cap add ios` → open in Xcode (requires a Mac) → build, sign, upload via Transporter/Xcode.
3. App Store Connect listing + screenshots + review — typically **1–3 days**.

### Before a *real* public launch (important)
- Get **written consent** from the actual organizations (Kechara, PERTIWI, SPCA…) or swap in fictional ones — the demo data is realistic on purpose, but you can't publicly publish a service claiming to represent them without permission.
- Replace the plain-text password storage with salted hashing.
- Move the QR/PDF flows behind HTTPS (any managed host gives this free).

---

## Submission checklist for tonight (11 PM)

- [ ] GitHub repo pushed (code + `docs/REPORT.md`)
- [ ] Live URL hosted (Render/Railway)
- [ ] Demo video: browse → sign up → apply → QR check-in (org scan) → certificate download → public verify → WhatsApp chat → transit route (record 3–5 min, upload to YouTube unlisted)
- [ ] `test-e2e.mjs` output pasted in the README or report
- [ ] In the video/report: explain "frontend connects to the Java backend through REST calls; all logic is in Java" (section 1 of REPORT.md)
