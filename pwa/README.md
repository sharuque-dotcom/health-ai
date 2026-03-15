# SOL PWA — Browser & Mobile Web App

> SOL running in your browser. Works on desktop, mobile, and installable as a PWA on any device.

## Quick Start

```bash
# 1. Install dependencies (already done if you cloned this repo)
npm install

# 2. Set up environment
cp .env.example .env
# Edit .env and add your keys:
#   CLAUDE_API_KEY=sk-ant-...
#   OURA_API_KEY=your_oura_personal_access_token

# 3. Start SOL (server + PWA together)
npm run dev
```

Open **http://localhost:5173** in your browser.

The green dot (top right of the app) = server connected. Red = run `npm run server`.

## Install as PWA on Phone

1. Open http://localhost:5173 in Chrome or Safari on your phone
2. Tap Share → "Add to Home Screen" (iOS) or the install icon (Android)
3. SOL is now a full-screen app on your device — no App Store needed

## Get Your API Keys

- **Claude API key** → https://console.anthropic.com
- **Oura Personal Access Token** → https://cloud.ouraring.com/personal-access-tokens

## Screens

| Screen | Description |
|---|---|
| **Home** | Readiness score, vitals, SOL morning brief, active habits |
| **SOL** | Streaming AI chat with agent activity visualization |
| **Journal** | Daily reflection with SOL's analysis, mood/energy tracking |
| **Health** | 7-day trend charts (HRV, sleep, readiness) |
| **Soul** | Direct sol.md editor — everything SOL knows about you |

## Architecture

```
PWA (React/Vite) → localhost:3001 (Express proxy)
                      ├── Claude API (streaming SSE)
                      ├── Oura Ring API v2
                      └── Health check
```

API keys never touch the browser — they live only in the server process.
