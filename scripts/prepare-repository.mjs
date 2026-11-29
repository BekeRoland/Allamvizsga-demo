import { cp, mkdir, access } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const target = path.join(root, '.deploy', 'github-upload');
let exists = false;
try { await access(target); exists = true; } catch (error) { if (error.code !== 'ENOENT') throw error; }
if (exists) throw new Error('The upload copy already exists. Review it before preparing another copy.');
await mkdir(target, { recursive: true });
for (const file of ['.gitignore', '.gitattributes', 'LICENSE', 'README.md', 'render.yaml',
  '.github', 'docs', 'scripts', 'security/pom.xml', 'security/mvnw', 'security/mvnw.cmd',
  'security/.mvn', 'security/.gitignore', 'security/.dockerignore', 'security/.env.example',
  'security/Dockerfile', 'security/src']) {
  await cp(path.join(root, file), path.join(target, file), { recursive: true });
}
await cp(path.join(root, 'Wesite'), path.join(target, 'Wesite'), {
  recursive: true,
  filter: source => !['frontend', 'asd.html', 'rbf.png'].includes(path.basename(source))
    && !path.basename(source).startsWith('.env')
});
console.log('Prepared .deploy/github-upload without Git history. Scan before committing.');
