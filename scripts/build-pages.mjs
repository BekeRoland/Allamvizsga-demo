import { mkdir, copyFile, cp, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const url = new URL(process.env.API_BASE_URL || '');
if (url.protocol !== 'https:' || url.username || url.password || url.search || url.hash || url.pathname !== '/') {
  throw new Error('API_BASE_URL must be the HTTPS backend origin, e.g. https://your-api.onrender.com');
}
const output = path.join(root, '.deploy', 'pages');
await mkdir(output, { recursive: true });
// Explicit public files: exclude React scaffold, experiments and local settings.
const files = [
  'index.html', 'login.html', 'profile.html', 'products.html', 'reports.html',
  'export.html', 'forgotpassword.html', 'reset-password.html', 'verify.html',
  'style.css', 'login.css', 'api.js', 'script.js', 'login.js', 'profile.js',
  'products.js', 'costs.js', 'export.js', 'logo.svg', 'fb.svg', 'linkedin.svg',
  'apps.svg', 'income.svg', 'google.svg', 'burger-menu.svg', 'stock.svg', 'profile.png'
];
for (const file of files) await copyFile(path.join(root, 'Wesite', file), path.join(output, file));
await cp(path.join(root, 'Wesite', 'svg'), path.join(output, 'svg'), { recursive: true });
await writeFile(path.join(output, 'config.js'), `window.APP_CONFIG = Object.freeze(${JSON.stringify({ apiBaseUrl: url.origin })});\n`);
await writeFile(path.join(output, '.nojekyll'), '');
console.log(`Prepared ${files.length} public files and SVG assets.`);
