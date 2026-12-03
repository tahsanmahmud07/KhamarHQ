# Khamar — Livestock Farm Assistant (Frontend)

Mobile-first React 18 + Vite + TypeScript PWA for beginner cow and goat farmers in Bangladesh. Connects to the Khamar Java REST backend (`backend/docs/openapi.yaml`) and also supports full offline demo mode via MSW (`VITE_USE_MOCKS=true`).

## 1. Install & Run

```bash
npm install
```

### Run with mock API (no Java backend required)

1. Ensure `.env` has:
   ```env
   VITE_API_BASE_URL=http://localhost:8080/api/v1
   VITE_USE_MOCKS=true
   ```
2. Generate the MSW service worker file once (if not already present in `public/`):
   ```bash
   npx msw init public/ --save
   ```
3. Start the dev server:
   ```bash
   npm run dev
   ```
   Sign in with `demo@khamar.local` / `password123` (or register any new account).

### Run against the real Java backend

1. Start the Java backend (`ApiMain` or `java -jar target/khamar-backend.jar`) with `SERVER_ALLOWEDORIGIN=http://localhost:5173`.
2. Update `.env`:
   ```env
   VITE_API_BASE_URL=http://localhost:8080/api/v1
   VITE_USE_MOCKS=false
   ```
3. Run `npm run dev`.

## 2. Environment Variables

| Variable | Description |
| --- | --- |
| `VITE_API_BASE_URL` | Base URL of the backend including `/api/v1`. Must be HTTPS in production to avoid mixed-content blocking. |
| `VITE_USE_MOCKS` | Set to `true` for local mock demo mode. Must be `false` (or unset) in production builds so MSW is excluded from the bundle. |

See `.env.example`.

## 3. Build & Test

```bash
npm run build
npm test
```

## 4. Deploy the Web Build

Both `public/_redirects` (`/* /index.html 200`) and `vercel.json` (rewrites to `/index.html`) are included so deep links and browser refreshes work on static hosts.

- **Cloudflare Pages**: Connect the repo, set root directory to `frontend`, build command `npm run build`, output directory `dist`, and set `VITE_API_BASE_URL=https://<your-api-host>/api/v1` and `VITE_USE_MOCKS=false` in build environment variables.
- **Netlify**: Same build command (`npm run build`), publish directory `dist`, and environment variables (`public/_redirects` is picked up automatically).
- **Vercel**: Set root directory to `frontend`, framework preset Vite, add `VITE_API_BASE_URL` and `VITE_USE_MOCKS=false` (`vercel.json` handles SPA rewrites).

## 5. Packaging for the Android Play Store Later

### Option A: Capacitor (recommended when native plugins are needed)

1. Build the production web bundle:
   ```bash
   VITE_USE_MOCKS=false VITE_API_BASE_URL=https://<your-api-host>/api/v1 npm run build
   ```
2. Install Capacitor (do this when ready to package):
   ```bash
   npm install @capacitor/core @capacitor/android
   npm install -D @capacitor/cli
   npx cap init "Khamar" "com.khamar.app" --web-dir dist
   npx cap add android
   ```
3. Sync web assets and open Android Studio:
   ```bash
   npx cap sync android
   npx cap open android
   ```
4. In Android Studio, configure your signing keystore and build a signed `.aab` (Android App Bundle) for Google Play Console.

### Option B: Trusted Web Activity (TWA) via Bubblewrap

1. Deploy the HTTPS PWA to Cloudflare Pages, Netlify, or Vercel.
2. Run `npx @bubblewrap/cli init --manifest https://<your-web-host>/manifest.webmanifest`.
3. Upload the generated `.well-known/assetlinks.json` to `public/.well-known/assetlinks.json` and redeploy.
4. Run `npx @bubblewrap/cli build` to produce a signed Play Store `.aab`.
