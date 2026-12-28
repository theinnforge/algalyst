import { spawnSync } from 'node:child_process';
import {
  cp,
  mkdtemp,
  readFile,
  rm,
  symlink,
  writeFile,
} from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

// Inject faults only in disposable copies. Never modify the working tree.
const repository = fileURLToPath(new URL('../', import.meta.url));
const backend = process.argv.includes('--backend');
const windows = process.platform === 'win32';
const maven = windows ? 'mvnw.cmd' : './mvnw';
const npmCommand = windows ? 'npm.cmd' : 'npm';
const scratch = await mkdtemp(join(tmpdir(), 'algalyst-gates-'));

function run(command, cwd, expectedSuccess) {
  const result = spawnSync(command, {
    cwd,
    shell: true,
    encoding: 'utf8',
    timeout: 300000,
  });
  if (
    result.error ||
    result.status === null ||
    (expectedSuccess ? result.status !== 0 : result.status === 0)
  ) {
    throw new Error(
      `Unexpected gate result for ${command}\n${result.error || ''}\n${result.stdout}\n${result.stderr}`,
    );
  }
}

try {
  for (const path of [
    'apps',
    'services',
    'packages',
    'scripts',
    'infra',
    '.github',
    'package.json',
    'tsconfig.base.json',
    '.prettierrc.json',
    '.prettierignore',
    '.oxlintrc.json',
    'compose.yaml',
  ]) {
    await cp(join(repository, path), join(scratch, path), {
      recursive: true,
      filter: (source) =>
        !/(?:^|[/\\])(?:node_modules|target|dist|\.expo|\.gradle|build)(?:[/\\]|$)/.test(
          source,
        ) &&
        !source.startsWith(join(repository, 'apps/android/android')) &&
        !source.startsWith(join(repository, 'apps/android/ios')),
    });
  }
  await symlink(
    join(repository, 'node_modules'),
    join(scratch, 'node_modules'),
    windows ? 'junction' : 'dir',
  );
  const cwd = backend ? join(scratch, 'services/identity-service') : scratch;
  console.log(
    `Verifying the ${backend ? 'backend' : 'web/shared'} baseline...`,
  );
  run(
    backend ? `${maven} --batch-mode verify` : `${npmCommand} run check`,
    cwd,
    true,
  );
  console.log('Baseline passed. Checking deliberate faults...');
  const faults = backend
    ? [
        [
          'Java formatting',
          'src/main/java/com/algalyst/IdentityServiceApplication.java',
          (s) => s.replace('public class', 'public  class'),
          `${maven} --batch-mode spotless:check`,
        ],
        [
          'Java static analysis',
          'src/main/java/com/algalyst/IdentityServiceApplication.java',
          (s) =>
            s.replace(
              'import org.springframework.boot.SpringApplication;',
              'import org.springframework.boot.*;',
            ),
          `${maven} --batch-mode checkstyle:check`,
        ],
        [
          'Java compilation',
          'src/main/java/com/algalyst/IdentityServiceApplication.java',
          (s) => s.replace('SpringApplication.run', 'MissingApplication.run'),
          `${maven} --batch-mode compiler:compile`,
        ],
        [
          'Java tests',
          'src/test/java/com/algalyst/health/HealthHttpTest.java',
          (s) => s.replace('assertEquals(200,', 'assertEquals(201,'),
          `${maven} --batch-mode test-compile surefire:test`,
        ],
      ]
    : [
        [
          'formatting',
          'apps/web/src/App.tsx',
          (s) => `${s}\nexport const formattingFault={value:"gate"};\n`,
          `${npmCommand} run format:check`,
        ],
        [
          'lint',
          'apps/web/src/App.tsx',
          (s) => `${s}\ndebugger;\n`,
          `${npmCommand} run lint`,
        ],
        [
          'types',
          'apps/web/src/App.tsx',
          (s) => `${s}\nexport const invalid: string = 123;\n`,
          `${npmCommand} run typecheck`,
        ],
        [
          'build',
          'apps/web/src/main.tsx',
          (s) => `import './missing-build-input';\n${s}`,
          `${npmCommand} run build`,
        ],
        [
          'Android application types',
          'apps/android/App.tsx',
          (s) => `${s}\nexport const invalidAndroidType: string = 123;\n`,
          `${npmCommand} run typecheck --workspace @algalyst/android`,
        ],
        [
          'Android strict null checking',
          'apps/android/App.tsx',
          (s) => `${s}\nexport const invalidAndroidNull: string = null;\n`,
          `${npmCommand} run typecheck --workspace @algalyst/android`,
        ],
        [
          'tests',
          'packages/shared/src/index.test.mjs',
          (s) =>
            s.replace(
              "assert.equal(isHealthResponse({ status: 'UP' }), true)",
              "assert.equal(isHealthResponse({ status: 'UP' }), false)",
            ),
          `${npmCommand} test`,
        ],
      ];
  for (const [name, path, change, configuredCommand] of faults) {
    const target = join(cwd, path);
    const original = await readFile(target, 'utf8');
    const changed = change(original);
    if (changed === original)
      throw new Error(`${name}: fault injection did not change the fixture`);
    await writeFile(target, changed);
    try {
      run(configuredCommand, cwd, false);
      console.log(`${name}: configured check rejected the deliberate fault`);
    } finally {
      await writeFile(target, original);
    }
  }
  console.log(
    `${backend ? 'Backend' : 'Web/shared'} gate verification passed.`,
  );
} finally {
  await rm(scratch, {
    recursive: true,
    force: true,
    maxRetries: 3,
    retryDelay: 100,
  });
}
