import assert from 'node:assert/strict';
import { test } from 'node:test';
import { runRepositoryCommand } from './retry-build.mjs';

test('backs off on repository throttling and stops after recovery', async () => {
  const waits = [];
  let calls = 0;
  await runRepositoryCommand('build', [], {
    run: async () => ({
      status: ++calls < 3 ? 22 : 0,
      output: 'curl: (22) The requested URL returned error: 429',
    }),
    wait: async (delay) => waits.push(delay),
  });
  assert.equal(calls, 3);
  assert.deepEqual(waits, [30000, 60000]);
});

test('refreshes Gradle dependency metadata only on a resolution retry', async () => {
  const environments = [];
  const originalRefresh = process.env.CI_REFRESH_DEPENDENCIES;
  await runRepositoryCommand('gradle', [], {
    gradle: true,
    run: async (_command, _args, env) => {
      environments.push(env);
      return {
        status: environments.length === 1 ? 1 : 0,
        output:
          "Could not resolve all artifacts for configuration 'classpath'.",
      };
    },
    wait: async () => {},
  });
  assert.equal(environments[0].CI_REFRESH_DEPENDENCIES, originalRefresh);
  assert.equal(process.env.CI_REFRESH_DEPENDENCIES, originalRefresh);
  assert.equal(environments[1].CI_REFRESH_DEPENDENCIES, '1');
});

test('fails immediately for compilation, test and database fixture failures', async () => {
  for (const output of [
    'Compilation failed: unresolved reference MissingInput',
    'Tests run: 2, Failures: 1; expected HTTP 429 but was 200',
    'PessimisticLockingFailureException: ERROR: deadlock detected; Tests run: 44, Errors: 1',
  ]) {
    let calls = 0;
    await assert.rejects(
      runRepositoryCommand('build', [], {
        gradle: true,
        run: async () => ({ status: ++calls, output }),
        wait: async () => assert.fail('Should not wait'),
      }),
      /failed/,
    );
    assert.equal(calls, 1);
  }
});

test('persistent repository failures remain failures after three attempts', async () => {
  let calls = 0;
  await assert.rejects(
    runRepositoryCommand('build', [], {
      run: async () => ({
        status: ++calls,
        output: 'Could not transfer artifact from central',
      }),
      wait: async () => {},
    }),
    /failed/,
  );
  assert.equal(calls, 3);
});
