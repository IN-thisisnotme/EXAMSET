import fs from 'node:fs';
import path from 'node:path';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { viteSingleFile } from 'vite-plugin-singlefile';

// [DEPRECATED 2026-12-14] Reason: Replaced module-level process.env.VITE_OFFLINE_SINGLEFILE check with mode-aware defineConfig(({ mode }) => ...) so Windows and POSIX builds work identically. Restore if: static config export is required.
// const isOfflineSingleFile = process.env.VITE_OFFLINE_SINGLEFILE === 'true';
const pkgJson = JSON.parse(
  fs.readFileSync(path.resolve(__dirname, 'package.json'), 'utf8')
) as { version?: string };
const appBuildId = `${pkgJson.version || '2.5.0'}-${Date.now()}`;

/**
 * Copies the compiled single-file index.html to offline/ExamSet-Standalone.html
 * cleanly so offline browsers can launch it directly via double-click or local HTTP.
 */
function renameOfflineStandaloneHtml(isOfflineSingleFile: boolean) {
  return {
    name: 'examset-offline-standalone-output',
    closeBundle() {
      if (!isOfflineSingleFile) return;
      const outDir = path.resolve(__dirname, 'offline');
      const builtIndex = path.join(outDir, 'index.html');
      const targetHtml = path.join(outDir, 'ExamSet-Standalone.html');
      if (fs.existsSync(builtIndex)) {
        const html = fs
          .readFileSync(builtIndex, 'utf8')
          .replace('<script type="module" crossorigin>', '<script type="module">');
        fs.writeFileSync(targetHtml, html, 'utf8');
        fs.unlinkSync(builtIndex);
      }
    },
  };
}

const onlinePdfWorkerLoaderPath = path.resolve(__dirname, 'src/utils/pdfWorkerLoader.ts');
const onlinePdfWorkerLoaderNoExt = path.resolve(__dirname, 'src/utils/pdfWorkerLoader');
const offlinePdfWorkerLoaderPath = path.resolve(
  __dirname,
  'src/utils/pdfWorkerLoader.offline.ts'
);

function aliasOfflinePdfWorkerPlugin(isOfflineSingleFile: boolean) {
  return {
    name: 'examset-offline-pdf-worker-alias',
    enforce: 'pre' as const,
    resolveId(source: string, importer?: string) {
      if (!isOfflineSingleFile || !importer) return null;
      if (!source.startsWith('.')) return null;
      const resolved = path.resolve(path.dirname(importer), source);
      if (
        resolved === onlinePdfWorkerLoaderPath ||
        resolved === onlinePdfWorkerLoaderNoExt
      ) {
        return offlinePdfWorkerLoaderPath;
      }
      return null;
    },
  };
}

const PDFJS_ASSET_FOLDERS = ['wasm', 'cmaps', 'standard_fonts'] as const;
const PDFJS_ASSET_MIME_TYPES: Record<string, string> = {
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.wasm': 'application/wasm',
  '.bcmap': 'application/octet-stream',
  '.pfb': 'application/octet-stream',
  '.ttf': 'font/ttf',
  '.txt': 'text/plain; charset=utf-8',
};

function createPdfjsStaticMiddleware() {
  const pdfjsRoot = path.resolve(__dirname, 'node_modules/pdfjs-dist');
  return (
    req: { method?: string; url?: string },
    res: {
      statusCode: number;
      setHeader: (name: string, value: string) => void;
      end: (body?: string) => void;
    } & NodeJS.WritableStream,
    next: () => void
  ) => {
    const method = (req.method || 'GET').toUpperCase();
    if (method !== 'GET' && method !== 'HEAD') {
      next();
      return;
    }
    const rawPathOnly = (req.url || '').split('?')[0].split('#')[0];
    const match = /^\/pdfjs\/(wasm|cmaps|standard_fonts)\/(.+)$/.exec(rawPathOnly);
    if (!match) {
      next();
      return;
    }
    const [, folder, encodedRest] = match;
    if (/(^|[\\/])\.\.([\\/]|$)/i.test(encodedRest) || /%2e%2e/i.test(encodedRest)) {
      res.statusCode = 403;
      res.end('Forbidden');
      return;
    }
    let relPath: string;
    try {
      relPath = decodeURIComponent(encodedRest).replace(/^\/+/, '');
    } catch {
      res.statusCode = 400;
      res.end('Bad Request');
      return;
    }
    if (!relPath || relPath.includes('\\') || relPath.includes('\0')) {
      res.statusCode = 403;
      res.end('Forbidden');
      return;
    }
    const folderRoot = path.resolve(pdfjsRoot, folder);
    const resolved = path.resolve(folderRoot, relPath);
    if (!resolved.startsWith(`${folderRoot}${path.sep}`)) {
      res.statusCode = 403;
      res.end('Forbidden');
      return;
    }
    if (!fs.existsSync(resolved) || !fs.statSync(resolved).isFile()) {
      next();
      return;
    }
    const ext = path.extname(resolved).toLowerCase();
    res.statusCode = 200;
    res.setHeader('Content-Type', PDFJS_ASSET_MIME_TYPES[ext] || 'application/octet-stream');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    if (method === 'HEAD') {
      res.end();
      return;
    }
    fs.createReadStream(resolved).pipe(res);
  };
}

function pdfjsAssetsPlugin(outDirName: string) {
  return {
    name: 'examset-pdfjs-static-assets',
    configureServer(server: { middlewares: { use: (fn: ReturnType<typeof createPdfjsStaticMiddleware>) => void } }) {
      server.middlewares.use(createPdfjsStaticMiddleware());
    },
    configurePreviewServer(server: { middlewares: { use: (fn: ReturnType<typeof createPdfjsStaticMiddleware>) => void } }) {
      server.middlewares.use(createPdfjsStaticMiddleware());
    },
    closeBundle() {
      const pdfjsRoot = path.resolve(__dirname, 'node_modules/pdfjs-dist');
      const targetBase = path.resolve(__dirname, outDirName, 'pdfjs');
      for (const folder of PDFJS_ASSET_FOLDERS) {
        const srcDir = path.join(pdfjsRoot, folder);
        if (!fs.existsSync(srcDir)) continue;
        const destDir = path.join(targetBase, folder);
        fs.mkdirSync(path.dirname(destDir), { recursive: true });
        fs.cpSync(srcDir, destDir, { recursive: true, force: true });
      }
    },
  };
}

export default defineConfig(({ mode }) => {
  const isOfflineSingleFile =
    mode === 'offline' || process.env.VITE_OFFLINE_SINGLEFILE === 'true';

  return {
    base: isOfflineSingleFile ? './' : '/',
    define: {
      __APP_BUILD_ID__: JSON.stringify(appBuildId),
      __OFFLINE_SINGLEFILE__: JSON.stringify(isOfflineSingleFile),
    },
    resolve: isOfflineSingleFile
      ? {
          alias: {
            [onlinePdfWorkerLoaderPath]: offlinePdfWorkerLoaderPath,
          },
        }
      : undefined,
    plugins: [
      aliasOfflinePdfWorkerPlugin(isOfflineSingleFile),
      pdfjsAssetsPlugin(isOfflineSingleFile ? 'offline' : 'dist'),
      react(),
      ...(isOfflineSingleFile
        ? [
            viteSingleFile({ removeViteModuleLoader: true }),
            renameOfflineStandaloneHtml(isOfflineSingleFile),
          ]
        : []),
    ],
    build: {
      outDir: isOfflineSingleFile ? 'offline' : 'dist',
      emptyOutDir: !isOfflineSingleFile,
      assetsInlineLimit: isOfflineSingleFile ? 100_000_000 : 4096,
      cssCodeSplit: !isOfflineSingleFile,
      sourcemap: false,
      chunkSizeWarningLimit: 600,
      rollupOptions: isOfflineSingleFile
        ? {
            output: {
              inlineDynamicImports: true,
            },
          }
        : {
            output: {
              manualChunks: {
                'react-vendor': ['react', 'react-dom'],
                icons: ['lucide-react'],
                'pdfjs-vendor': ['pdfjs-dist'],
              },
            },
          },
    },
    server: {
      host: true,
      port: 5173,
    },
    preview: {
      host: true,
      port: 4173,
    },
  };
});
