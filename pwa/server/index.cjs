/**
 * SOL API Proxy Server
 * Keeps API keys safe — never exposed to the browser.
 * Proxies: Claude API (streaming SSE) + Oura Ring v2 API
 */
const express = require('express')
const cors = require('cors')
const https = require('https')
const path = require('path')
const fs = require('fs')

// Load .env from pwa directory
const envPath = path.join(__dirname, '..', '.env')
if (fs.existsSync(envPath)) {
  const envContent = fs.readFileSync(envPath, 'utf8')
  envContent.split('\n').forEach(line => {
    const [key, ...vals] = line.split('=')
    if (key && !key.startsWith('#')) process.env[key.trim()] = vals.join('=').trim()
  })
}

const app = express()
const PORT = process.env.PORT || 3001

app.use(cors({ origin: ['http://localhost:5173', 'http://localhost:4173'] }))
app.use(express.json({ limit: '2mb' }))

// ─── Health Check ─────────────────────────────────────────────────────────────

app.get('/api/health', (req, res) => {
  res.json({
    status: 'ok',
    claude: !!process.env.CLAUDE_API_KEY,
    oura: !!process.env.OURA_API_KEY,
  })
})

// ─── Claude API Proxy (Streaming SSE) ────────────────────────────────────────

app.post('/api/claude/stream', (req, res) => {
  const apiKey = process.env.CLAUDE_API_KEY
  if (!apiKey) return res.status(500).json({ error: 'CLAUDE_API_KEY not configured' })

  const body = JSON.stringify({
    model: 'claude-sonnet-4-6',
    max_tokens: 4096,
    stream: true,
    ...req.body
  })

  // Set up SSE headers
  res.setHeader('Content-Type', 'text/event-stream')
  res.setHeader('Cache-Control', 'no-cache')
  res.setHeader('Connection', 'keep-alive')
  res.setHeader('X-Accel-Buffering', 'no')

  const options = {
    hostname: 'api.anthropic.com',
    path: '/v1/messages',
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(body),
      'x-api-key': apiKey,
      'anthropic-version': '2023-06-01',
    }
  }

  const claudeReq = https.request(options, (claudeRes) => {
    claudeRes.on('data', chunk => {
      res.write(chunk)
    })
    claudeRes.on('end', () => {
      res.write('data: [DONE]\n\n')
      res.end()
    })
    claudeRes.on('error', err => {
      res.write(`data: ${JSON.stringify({ error: err.message })}\n\n`)
      res.end()
    })
  })

  claudeReq.on('error', err => {
    res.write(`data: ${JSON.stringify({ error: err.message })}\n\n`)
    res.end()
  })

  claudeReq.write(body)
  claudeReq.end()

  // Handle client disconnect
  req.on('close', () => claudeReq.destroy())
})

// ─── Claude API Proxy (Non-Streaming) ────────────────────────────────────────

app.post('/api/claude/message', (req, res) => {
  const apiKey = process.env.CLAUDE_API_KEY
  if (!apiKey) return res.status(500).json({ error: 'CLAUDE_API_KEY not configured' })

  const body = JSON.stringify({
    model: 'claude-sonnet-4-6',
    max_tokens: 4096,
    stream: false,
    ...req.body
  })

  const options = {
    hostname: 'api.anthropic.com',
    path: '/v1/messages',
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(body),
      'x-api-key': apiKey,
      'anthropic-version': '2023-06-01',
    }
  }

  let responseData = ''
  const claudeReq = https.request(options, (claudeRes) => {
    claudeRes.on('data', chunk => { responseData += chunk })
    claudeRes.on('end', () => {
      try {
        res.status(claudeRes.statusCode).json(JSON.parse(responseData))
      } catch {
        res.status(500).json({ error: 'Failed to parse Claude response' })
      }
    })
  })

  claudeReq.on('error', err => res.status(500).json({ error: err.message }))
  claudeReq.write(body)
  claudeReq.end()
})

// ─── Oura API Proxy ───────────────────────────────────────────────────────────

app.get('/api/oura/*ouraPath', (req, res) => {
  const apiKey = process.env.OURA_API_KEY
  if (!apiKey) return res.status(500).json({ error: 'OURA_API_KEY not configured' })

  const subpath = req.params.ouraPath
  const queryString = new URLSearchParams(req.query).toString()
  const ouraPath = `/v2/usercollection/${subpath}${queryString ? '?' + queryString : ''}`

  const options = {
    hostname: 'api.ouraring.com',
    path: ouraPath,
    method: 'GET',
    headers: { 'Authorization': `Bearer ${apiKey}` }
  }

  let data = ''
  const ouraReq = https.request(options, (ouraRes) => {
    ouraRes.on('data', chunk => { data += chunk })
    ouraRes.on('end', () => {
      try {
        res.status(ouraRes.statusCode).json(JSON.parse(data))
      } catch {
        res.status(500).json({ error: 'Failed to parse Oura response' })
      }
    })
  })

  ouraReq.on('error', err => res.status(500).json({ error: err.message }))
  ouraReq.end()
})

app.listen(PORT, () => {
  console.log(`\n  SOL API Server running on http://localhost:${PORT}`)
  console.log(`  Claude API: ${process.env.CLAUDE_API_KEY ? '✓ configured' : '✗ missing CLAUDE_API_KEY'}`)
  console.log(`  Oura API:   ${process.env.OURA_API_KEY ? '✓ configured' : '✗ missing OURA_API_KEY'}`)
  console.log(`\n  Start the PWA: npm run dev:web\n`)
})
