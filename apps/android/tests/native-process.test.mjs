import assert from 'node:assert/strict';
import { test } from 'node:test';
import { getNativeInvocation } from '../config/native-process.cjs';

test('Windows runs the fixed Gradle batch command through cmd.exe without shell mode', () => {
  assert.deepEqual(
    getNativeInvocation(
      'gradlew.bat',
      ['--no-daemon', '--console=plain', ':app:assembleDebug'],
      'win32',
      'C:\\Windows\\System32\\cmd.exe',
    ),
    {
      file: 'C:\\Windows\\System32\\cmd.exe',
      args: [
        '/d',
        '/s',
        '/c',
        'gradlew.bat --no-daemon --console=plain :app:assembleDebug',
      ],
    },
  );
});

test('native executables and Unix Gradle preserve separate arguments and paths containing spaces', () => {
  for (const [file, platform] of [
    ['C:\\Program Files\\Java\\jdk-21\\bin\\java.exe', 'win32'],
    ['./gradlew', 'linux'],
  ]) {
    const args = ['-version'];
    assert.deepEqual(getNativeInvocation(file, args, platform), { file, args });
  }
});

test('the Windows batch boundary rejects shell syntax and unsupported batch files', () => {
  for (const arg of [
    'x & calc',
    '%PATH%',
    '!PATH!',
    '^x',
    'x|y',
    'x>y',
    '"x"',
    'x\ny',
  ]) {
    assert.throws(
      () => getNativeInvocation('gradlew.bat', [arg], 'win32'),
      /Unsupported Gradle argument/,
    );
  }
  assert.throws(
    () => getNativeInvocation('other.bat', [], 'win32'),
    /Unsupported batch command/,
  );
});
