import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import {
  access,
  copyFile,
  mkdir,
  mkdtemp,
  readFile,
  rm,
  writeFile,
} from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

if (process.platform !== 'win32') {
  throw new Error(
    'Run this Windows wrapper recovery check from Windows PowerShell.',
  );
}

const scratch = await mkdtemp(join(tmpdir(), 'algalyst-wrapper-'));
const cache = join(scratch, '.mvn', 'wrapper');
const jar = join(cache, 'maven-wrapper.jar');
const temporary = `${jar}.download`;
const propertiesPath = join(cache, 'maven-wrapper.properties');
const source = new URL('../services/identity-service/', import.meta.url);

async function exists(path) {
  try {
    await access(path);
    return true;
  } catch (error) {
    if (error.code === 'ENOENT') return false;
    throw error;
  }
}

function invoke(expectedSuccess) {
  const result = spawnSync('mvnw.cmd --version', {
    cwd: scratch,
    shell: true,
    encoding: 'utf8',
    timeout: 180000,
  });
  if (
    result.error ||
    result.status === null ||
    (expectedSuccess ? result.status !== 0 : result.status === 0)
  ) {
    throw new Error(
      `Unexpected wrapper result (expected ${expectedSuccess ? 'success' : 'failure'}; exit=${result.status}; signal=${result.signal || 'none'})\n${result.error || ''}\nstdout: ${result.stdout || '(empty)'}\nstderr: ${result.stderr || '(empty)'}`,
    );
  }
  return result;
}

try {
  await mkdir(cache, { recursive: true });
  await copyFile(new URL('mvnw.cmd', source), join(scratch, 'mvnw.cmd'));
  const properties = await readFile(
    new URL('.mvn/wrapper/maven-wrapper.properties', source),
    'utf8',
  );
  const failedDownload = properties.replace(
    /^wrapperUrl=.*/m,
    'wrapperUrl=https://127.0.0.1:1/algalyst-wrapper-probe.jar',
  );
  assert.notEqual(
    failedDownload,
    properties,
    'Expected a configurable wrapper URL',
  );
  await writeFile(propertiesPath, failedDownload);
  await writeFile(temporary, 'Leftover partial-download probe\n');

  console.log(
    'Checking expected download failure and temporary-file cleanup...',
  );
  invoke(false);
  assert.equal(
    await exists(jar),
    false,
    'Failed download must not cache a final JAR',
  );
  assert.equal(
    await exists(temporary),
    false,
    'Failed download must remove partial data',
  );

  console.log('Retrying with the original Maven Central URL...');
  await writeFile(propertiesPath, properties);
  const retry = invoke(true);
  assert.equal(
    await exists(jar),
    true,
    'Successful retry must download the wrapper',
  );
  assert.equal(
    await exists(temporary),
    false,
    'Successful retry must leave no partial file',
  );
  console.log(retry.stdout.trim());
  console.log(
    'Windows wrapper failed-download cleanup and successful retry passed.',
  );
} finally {
  await rm(scratch, {
    recursive: true,
    force: true,
    maxRetries: 3,
    retryDelay: 100,
  });
}
