import { readFile } from 'node:fs/promises';

// Check published stable versions without changing manifests or the lockfile.
const root = new URL('../', import.meta.url);
const paths = [
  'package.json',
  'apps/web/package.json',
  'apps/android/package.json',
  'packages/shared/package.json',
];
const manifests = await Promise.all(
  paths.map(async (path) =>
    JSON.parse(await readFile(new URL(path, root), 'utf8')),
  ),
);
const internal = new Set(manifests.map((manifest) => manifest.name));
const pinned = new Map();
for (const manifest of manifests) {
  for (const [name, version] of Object.entries({
    ...manifest.dependencies,
    ...manifest.devDependencies,
  })) {
    if (!internal.has(name)) pinned.set(name, version);
  }
}
pinned.set('npm', manifests[0].engines.npm);

const results = await Promise.allSettled(
  [...pinned].map(async ([name, version]) => {
    const response = await fetch(
      `https://registry.npmjs.org/${encodeURIComponent(name)}/latest`,
      {
        signal: AbortSignal.timeout(15000),
      },
    );
    if (!response.ok)
      throw new Error(`${name}: registry HTTP ${response.status}`);
    const published = await response.json();
    if (!/^\d+\.\d+\.\d+$/.test(published.version)) {
      throw new Error(`${name}: latest tag does not identify a stable release`);
    }
    if (published.version !== version) {
      throw new Error(
        `${name}: pinned ${version}; latest stable ${published.version}`,
      );
    }
    console.log(`${name}: ${version} is current`);
  }),
);
for (let index = 0; index < results.length; index += 1) {
  const result = results[index];
  if (result.status === 'rejected') {
    console.error(`${[...pinned.keys()][index]}: ${result.reason.message}`);
    process.exitCode = 1;
  }
}
