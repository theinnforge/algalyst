import { spawn } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { setTimeout } from 'node:timers/promises';

function execute(command, args, env) {
  return new Promise((resolveResult, reject) => {
    const child = spawn(command, args, { env, shell: false });
    let output = '';
    for (const [stream, target] of [
      [child.stdout, process.stdout],
      [child.stderr, process.stderr],
    ]) {
      stream.on('data', (chunk) => {
        target.write(chunk);
        output = `${output}${chunk}`.slice(-524288);
      });
    }
    child.on('error', reject);
    child.on('close', (status) => resolveResult({ status, output }));
  });
}

export async function runRepositoryCommand(
  command,
  args,
  { run = execute, wait = setTimeout, gradle = false } = {},
) {
  for (let attempt = 0; attempt < 3; attempt++) {
    const env = { ...process.env };
    if (gradle && attempt > 0) env.CI_REFRESH_DEPENDENCIES = '1';
    const { status, output } = await run(command, args, env);
    if (status === 0) return;
    const repositoryFailure =
      /curl: \((?:6|7|22|28|35)\).*?(?:429|50[0234]|resolve host|connect|timed out|SSL)/i.test(
        output,
      ) ||
      /Could not transfer (?:artifact|metadata)/i.test(output) ||
      /Server returned HTTP response code: (?:429|50[0234]) for URL: https:\/\/(?:repo\.maven\.apache\.org|repo1\.maven\.org)\//i.test(
        output,
      ) ||
      (gradle &&
        /Could not (?:resolve all (?:artifacts|files)|GET ['"]https:\/\/|HEAD ['"]https:\/\/|find [\w.-]+:[\w.-]+:)/i.test(
          output,
        ));
    if (status === null || !repositoryFailure || attempt === 2) {
      throw new Error(
        `${command} failed (exit ${status}); no further retries.`,
      );
    }
    const delay = attempt === 0 ? 30000 : 60000;
    console.error(
      `Repository resolution failed; retrying in ${delay / 1000}s (${attempt + 2}/3).`,
    );
    await wait(delay);
  }
}

if (
  process.argv[1] &&
  resolve(process.argv[1]) === fileURLToPath(import.meta.url)
) {
  const args = process.argv.slice(2);
  const gradle = args[0] === '--gradle';
  if (gradle) args.shift();
  const command = args.shift();
  if (!command)
    throw new Error('Provide a CI build command and its arguments.');
  await runRepositoryCommand(command, args, { gradle }).catch((failure) => {
    console.error(failure.message);
    process.exitCode = 1;
  });
}
