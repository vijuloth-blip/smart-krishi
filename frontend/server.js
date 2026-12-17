const http = require('http');
const fs = require('fs');
const path = require('path');
const { exec } = require('child_process');

const PORT = process.env.PORT || 4200;
const BACKEND_HOST = process.env.BACKEND_HOST || '127.0.0.1';
const BACKEND_PORT = process.env.BACKEND_PORT || 8080;
const FRONTEND_URL = `http://localhost:${PORT}`;
const BACKEND_URL = `http://${BACKEND_HOST}:${BACKEND_PORT}`;

function openBrowser(url) {
  if (process.env.NO_OPEN === '1') return;
  let cmd;
  if (process.platform === 'win32') {
    cmd = `start "" "${url}"`;
  } else if (process.platform === 'darwin') {
    cmd = `open "${url}"`;
  } else {
    cmd = `xdg-open "${url}"`;
  }
  exec(cmd, (err) => {
    if (err) {
      console.log(`Could not auto-open browser. Open manually: ${url}`);
    }
  });
}

function onServerReady(mode) {
  console.log('======================================================');
  console.log(`SMART KRISHI Frontend (${mode})`);
  console.log(`Frontend URL: ${FRONTEND_URL}`);
  console.log(`Backend API:  ${BACKEND_URL}/api`);
  console.log('Opening web page in your default browser...');
  console.log('Press Ctrl+C to stop the server.');
  console.log('======================================================');
  openBrowser(FRONTEND_URL);
}

// Try starting with Express if npm install was run
let useExpress = false;
let express;
let createProxyMiddleware;

try {
  express = require('express');
  ({ createProxyMiddleware } = require('http-proxy-middleware'));
  useExpress = true;
} catch (_) {
  useExpress = false;
}

if (useExpress) {
  const app = express();

  // Proxy /api requests to Spring Boot backend (preserving /api prefix)
  app.use(
    createProxyMiddleware({
      target: BACKEND_URL,
      changeOrigin: true,
      pathFilter: '/api',
      on: {
        error: (err, req, res) => {
          if (!res.headersSent) {
            res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
          }
          res.end(
            JSON.stringify({
              error: `Backend server is not running on port ${BACKEND_PORT}. Please start SmartKrishiApplication in IntelliJ IDEA.`
            })
          );
        }
      }
    })
  );

  // Serve static frontend files
  app.use(express.static(__dirname));

  // Fallback to index.html for SPA routes
  app.get('*', (req, res) => {
    res.sendFile(path.join(__dirname, 'index.html'));
  });

  app.listen(PORT, () => onServerReady('Node.js + Express'));
} else {
  // Zero-dependency built-in Node.js HTTP server + /api proxy fallback
  const MIME_TYPES = {
    '.html': 'text/html; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.js': 'application/javascript; charset=utf-8',
    '.json': 'application/json; charset=utf-8',
    '.ts': 'text/plain; charset=utf-8',
    '.png': 'image/png',
    '.jpg': 'image/jpeg',
    '.jpeg': 'image/jpeg',
    '.svg': 'image/svg+xml',
    '.ico': 'image/x-icon'
  };

  const server = http.createServer((req, res) => {
    if (req.url.startsWith('/api')) {
      const proxyReq = http.request(
        {
          hostname: BACKEND_HOST,
          port: BACKEND_PORT,
          path: req.url,
          method: req.method,
          headers: { ...req.headers, host: `${BACKEND_HOST}:${BACKEND_PORT}` }
        },
        (proxyRes) => {
          res.writeHead(proxyRes.statusCode, proxyRes.headers);
          proxyRes.pipe(res, { end: true });
        }
      );

      proxyReq.on('error', () => {
        res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(
          JSON.stringify({
            error: `Backend server is not running on port ${BACKEND_PORT}. Please start SmartKrishiApplication in IntelliJ IDEA.`
          })
        );
      });

      req.pipe(proxyReq, { end: true });
      return;
    }

    const urlPath = decodeURIComponent(req.url.split('?')[0]);
    const safeRelPath = path.normalize(urlPath === '/' ? 'index.html' : urlPath.replace(/^\/+/, ''));
    let filePath = path.join(__dirname, safeRelPath);

    if (!filePath.startsWith(__dirname) || !fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
      filePath = path.join(__dirname, 'index.html');
    }

    const ext = path.extname(filePath).toLowerCase();
    fs.readFile(filePath, (err, content) => {
      if (err) {
        res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('Internal Server Error');
        return;
      }
      res.writeHead(200, { 'Content-Type': MIME_TYPES[ext] || 'application/octet-stream' });
      res.end(content);
    });
  });

  server.listen(PORT, () => onServerReady('Node.js Built-in Server'));
}
