# MASTER PROMPT: Livestock Farm Assistant (frontend)

You are a senior frontend engineer. Build the COMPLETE frontend for a livestock farming assistant for beginner farmers in Bangladesh (cows and goats). It talks to an existing Java REST backend whose contract is the OpenAPI file pasted at the end of this prompt. Do not ask me questions. Where something is unspecified, choose the simplest reasonable option and list it under "Assumptions" at the end.

## 1. Stack and constraints
- React 18 + Vite + TypeScript, installable PWA (web app manifest and a service worker for the app shell). Mobile-first, works well on a 360 px wide phone and scales up to desktop.
- Dependencies allowed: `react-router-dom`, `@tanstack/react-query`, `react-i18next` + `i18next`, `vite-plugin-pwa`, `zod`, `vitest`, `@testing-library/react`, `msw`. Plain CSS (CSS modules) only, no UI framework. Pin versions in `package.json`.
- The backend base URL comes from `VITE_API_BASE_URL`. Never hardcode URLs, tokens or secrets. Provide `.env.example`. The production site is served over HTTPS, so the API URL must also be HTTPS (browsers block mixed content).
- Shared conventions with the backend (follow exactly): money amounts are JSON numbers; dates are ISO `yyyy-MM-dd` strings; enums are UPPER_SNAKE strings exactly as returned by `GET /meta/options`; language is `EN` or `BN`; ids are strings. Error `code` values are exactly `INVALID_INPUT`, `UNAUTHORIZED`, `FORBIDDEN`, `NOT_FOUND`, `UNSUPPORTED_SPECIES`, `AI_UNAVAILABLE`, `TOO_MANY_ATTEMPTS`, `INTERNAL`. Each error code maps to an i18n key. On HTTP 503 the body has both `error` and `data.fallbackText`.
- The API client must be written strictly from the pasted OpenAPI contract: one typed function per endpoint, one place (`src/api/client.ts`) that adds the `Authorization: Bearer` header and unwraps the `{data, error}` envelope. If something in the UI needs an endpoint that is not in the contract, do not invent it; list it under "Missing from API".
- The code must build (`npm run build`) and tests must pass (`npm test`). Every import and every referenced component, hook and type must exist.

## 2. Languages
English is the default; Bangla is the second language. A language switch is always reachable (header and settings). Put all text in `src/i18n/en.json` and `src/i18n/bn.json` (real Bangla text, same keys in both; add a test that fails when the key sets differ). Use "Noto Sans Bengali" so Bangla renders correctly. The chosen language is sent to the backend where an endpoint takes a `language` field and is saved with `PATCH /me/language`. Format dates and numbers by locale; show amounts in Bangladeshi Taka.

## 3. Screens and the endpoint each one uses
1. Register and login (valid e-mail, password at least 8 characters, same rule as the backend): `POST /auth/register`, `POST /auth/login`, `GET /me`. Keep the token in memory and in `localStorage` for the session; log out on any 401.
2. Onboarding and farm creation: choose goal (dairy, beef, Qurbani, goat meat), farm name, budget: `POST /farms`, `GET /meta/options`.
3. Roadmap: shows the generated step-by-step plan as a timeline with due dates: `POST /farms/{farmId}/roadmap`, and `GET .../tasks?filter=all` to show it again later.
4. Dashboard: animal counts by species, open and overdue tasks, expenses, income, profit, today and tomorrow reminders: `GET /farms/{farmId}/dashboard`, `GET /farms/{farmId}/tasks?filter=reminders`.
5. Animals: list, add (species, name, age, weight, goal), detail with weight history and a simple weight chart drawn with inline SVG (no chart library): `GET/POST /farms/{farmId}/animals`, `GET .../animals/{animalId}`, `POST .../weights`, `POST .../health-records` (add a health note on the animal detail screen).
6. Feed plan: per animal, daily feed items in kg and daily cost: `GET .../animals/{animalId}/feed-plan`.
7. Health guide: symptom checklist built from `GET /meta/options?language=...` (the `symptoms` list per species) plus free text; result shows possible issue categories, first-aid steps, severity and the vet contact hint. If `callVetNow` is true show a prominent red banner "Call a veterinarian now". Always show the disclaimer returned by the API and never display anything that looks like a drug dose: `GET /meta/options`, `POST /health/advice`.
8. Tasks: tabs This week, Overdue, Reminders; mark done: `GET .../tasks?filter=...`, `POST .../tasks/{taskId}/complete`.
9. Finance: add expense or income with category, list, summary by category, total profit and profit per animal: `POST .../transactions`, `GET .../transactions`, `GET .../finance/summary`.
10. Profit calculator: setup costs (purchase, shed, equipment, other), monthly costs (feed, labor, medicine, other), expected units, price per unit and horizon in months (default 12); shows total investment, monthly cost and revenue, break-even months (or "not reachable") and ROI: `POST /calculators/roi`.
11. Qurbani weight target: current weight, target weight, target date; shows days left, required daily gain and whether it is realistic: `POST .../qurbani-target`.
12. Farm assistant: chat-style Q&A: `POST .../assistant/ask`. A 503 shows the fallback text from the response plus a short "AI is unavailable right now" note.
13. Settings: language, logout, app version.

## 4. UX rules
- Every screen has loading, empty, error and success states. Errors show the localized message, never raw JSON or stack traces.
- Large touch targets (at least 44 px), readable font sizes (at least 16 px body), high contrast, labels on all inputs, keyboard and screen-reader friendly.
- Forms validate with `zod` before sending and show field-level messages.
- Bottom tab bar on mobile (Dashboard, Animals, Tasks, Finance, More), sidebar on wide screens.
- Show an offline banner when the network is down. In this version, offline means the app shell opens and the last loaded data stays visible; changes are not queued.
- No hardcoded domain data (feed values, vaccine schedules, disease rules): everything comes from the API.
- The service worker caches only the app shell and static assets; API calls (`/api/`) must never be cached (network only).
- The backend may run on a free plan that sleeps when idle and needs up to about a minute to wake. On the first request after inactivity show a friendly "Server is waking up, please wait" state, allow up to 90 seconds, then offer Retry.

## 5. Development without the backend
Add `msw` handlers for every endpoint in the contract, switched on by `VITE_USE_MOCKS=true`, with realistic sample data for one farm, one cow and one goat, so the whole app can be demonstrated without the Java server. Mock code must be excluded from the production bundle (load it with a dynamic import only when `VITE_USE_MOCKS=true`). Handlers must follow the same `{data, error}` envelope as the real API.

## 6. Packaging for a store later
Include a `README.md` section explaining, step by step, how to wrap this PWA for Android with Capacitor (or as a Trusted Web Activity) for the Play Store, and how to deploy the web build to any static host. Do not add Capacitor as a dependency now. Also include `public/_redirects` (`/* /index.html 200`) and `vercel.json` rewrites so deep links and page refreshes work on static hosts, and a README section for deploying the web build to Cloudflare Pages, Netlify or Vercel with `VITE_API_BASE_URL` set at build time.

## 7. Tests and self-check
Tests (Vitest): API client envelope and 401 handling, the language-key test, form validation, and a render test for the health guide red banner and the dashboard. Before the final answer, silently check and fix: (a) every endpoint in the contract is used by at least one screen or is listed as unused; (b) no endpoint is called that is not in the contract; (c) all i18n keys exist in both languages; (d) no secrets or URLs are hardcoded; (e) imports, types and routes all resolve; (f) deep links work with the SPA fallback files and mocks are not in the production bundle; (g) the build and tests would pass.

## 8. Output format
1. Project tree, then a table: screen, route, endpoints used, components.
2. Every file in full, each in its own fenced block preceded by its relative path. No "..." and no "rest unchanged".
3. `README.md`: install, run with mocks, run against the real backend, environment variables, build, deploy, store packaging.
4. "Assumptions", "Missing from API", "Known limits".
If you run out of space, stop at a file boundary, write `CONTINUE-FROM: <next file path>`, and resume exactly there when I reply "continue".

## 9. API contract
Below is the OpenAPI file (`docs/openapi.yaml`) generated by the backend. Treat it as the single source of truth.

PASTE THE CONTENT OF docs/openapi.yaml HERE
