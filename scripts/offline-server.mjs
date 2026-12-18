#!/usr/bin/env node
import fs from 'node:fs';
import http from 'node:http';
import os from 'node:os';
import path from 'node:path';
import { execFile, spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const repoRoot = path.resolve(__dirname, '..');
const offlineDir = path.join(repoRoot, 'offline');
const standalonePath = path.join(offlineDir, 'ExamSet-Standalone.html');

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.htm': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.pdf': 'application/pdf',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.wasm': 'application/wasm',
  '.bcmap': 'application/octet-stream',
  '.pfb': 'application/octet-stream',
};

function parsePort(raw) {
  const n = Number.parseInt(String(raw ?? ''), 10);
  return Number.isInteger(n) && n > 0 && n <= 65535 ? n : 4173;
}

const port = parsePort(process.env.PORT || process.env.EXAMSET_OFFLINE_PORT);
const host = (process.env.HOST || '0.0.0.0').trim() || '0.0.0.0';
const noOpen =
  process.argv.includes('--no-open') ||
  process.env.OFFLINE_NO_OPEN === '1' ||
  process.env.CI === 'true';

if (!fs.existsSync(standalonePath)) {
  console.error(
    `Missing ${standalonePath}. Run "npm run build:offline" first.`
  );
  process.exit(1);
}

function getLanIpv4Addresses() {
  const ifaces = os.networkInterfaces();
  const out = [];
  for (const entries of Object.values(ifaces)) {
    if (!entries) continue;
    for (const info of entries) {
      if (info && info.family === 'IPv4' && !info.internal && info.address) {
        out.push(info.address);
      }
    }
  }
  return Array.from(new Set(out));
}

function commandExists(cmd) {
  return new Promise((resolve) => {
    const checker = process.platform === 'win32' ? 'where' : 'which';
    execFile(checker, [cmd], { timeout: 2000 }, (err) => {
      resolve(!err);
    });
  });
}

async function openUrlInBrowser(url) {
  if (noOpen) return;
  try {
    if (await commandExists('termux-open-url')) {
      spawn('termux-open-url', [url], { stdio: 'ignore', detached: true }).unref();
      return;
    }
    if (process.platform === 'android' && (await commandExists('am'))) {
      spawn(
        'am',
        ['start', '-a', 'android.intent.action.VIEW', '-d', url],
        { stdio: 'ignore', detached: true }
      ).unref();
      return;
    }
    if (process.platform === 'darwin') {
      spawn('open', [url], { stdio: 'ignore', detached: true }).unref();
      return;
    }
    if (process.platform === 'win32') {
      spawn('cmd', ['/c', 'start', '', url], { stdio: 'ignore', detached: true }).unref();
      return;
    }
    if (await commandExists('xdg-open')) {
      spawn('xdg-open', [url], { stdio: 'ignore', detached: true }).unref();
    }
  } catch {
    // Non-fatal if running in a headless terminal without a browser opener
  }
}

const server = http.createServer((req, res) => {
  const method = (req.method || 'GET').toUpperCase();
  if (method !== 'GET' && method !== 'HEAD') {
    res.writeHead(405, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Method Not Allowed');
    return;
  }

  const rawPathOnly = (req.url || '/').split('?')[0].split('#')[0];
  if (/(^|[\\/])\.\.([\\/]|$)/i.test(rawPathOnly) || /%2e%2e/i.test(rawPathOnly)) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Forbidden');
    return;
  }

  let reqPath = '/';
  try {
    const parsedUrl = new URL(req.url || '/', `http://127.0.0.1:${port}`);
    reqPath = decodeURIComponent(parsedUrl.pathname);
  } catch {
    res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Bad Request');
    return;
  }

  const relativePath =
    reqPath === '/' || reqPath === '' ? 'ExamSet-Standalone.html' : reqPath.replace(/^\/+/, '');
  const resolved = path.resolve(offlineDir, relativePath);
  const offlinePrefix = offlineDir.endsWith(path.sep) ? offlineDir : `${offlineDir}${path.sep}`;
  if (resolved !== standalonePath && !resolved.startsWith(offlinePrefix)) {
    res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Forbidden');
    return;
  }

  let targetFile = resolved;
  if (!fs.existsSync(targetFile) || fs.statSync(targetFile).isDirectory()) {
    // Serve the single-file app cleanly if client requests an SPA route
    targetFile = standalonePath;
  }

  const ext = path.extname(targetFile).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';

  res.writeHead(200, {
    'Content-Type': contentType,
    'Cache-Control': 'no-store, no-cache, must-revalidate',
    Pragma: 'no-cache',
    'X-Content-Type-Options': 'nosniff',
  });

  if (method === 'HEAD') {
    res.end();
    return;
  }

  fs.createReadStream(targetFile).pipe(res);
});

server.on('error', (err) => {
  if (err && err.code === 'EADDRINUSE') {
    console.error(
      `Port ${port} is already in use. Retry with PORT=4174 npm run offline`
    );
    process.exit(1);
  }
  console.error('Offline server failed to start:', err?.message || err);
  process.exit(1);
});

server.listen(port, host, () => {
  const localUrl = `http://127.0.0.1:${port}/ExamSet-Standalone.html`;
  const lanIps = getLanIpv4Addresses();
  console.log('');
  console.log('ExamSet Offline Standalone Server running');
  console.log(`  Bundle:         ${standalonePath}`);
  console.log(`  Local / Termux: ${localUrl}`);
  for (const ip of lanIps) {
    console.log(`  Android Wi-Fi:  http://${ip}:${port}/ExamSet-Standalone.html`);
  }
  console.log(`  ADB USB tip:    adb reverse tcp:${port} tcp:${port} -> ${localUrl}`);
  console.log('  Press Ctrl+C to stop');
  console.log('');
  void openUrlInBrowser(localUrl);
});
