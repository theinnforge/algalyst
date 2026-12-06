const { existsSync } = require('node:fs');
const path = require('node:path');
const native = require('../native-toolchain.json');

function isSupportedAndroidJavaVersion(version) {
  return [native.javaVersion, ...native.additionalJavaVersions].includes(
    version,
  );
}

function createAndroidJavaEnvironment(
  values,
  platform = process.platform,
  exists = existsSync,
) {
  const paths = platform === 'win32' ? path.win32 : path.posix;
  const standardHomes =
    platform === 'win32'
      ? [native.javaVersion, ...native.additionalJavaVersions].flatMap(
          (version) => [
            paths.join(
              values.ProgramFiles ?? 'C:\\Program Files',
              'Java',
              `jdk-${version}`,
            ),
            paths.join(
              values.ProgramFiles ?? 'C:\\Program Files',
              'Java',
              `jdk-${version.split('.')[0]}`,
            ),
          ],
        )
      : [];
  const standardHome = standardHomes.find((candidate) => exists(candidate));
  const home = values.ANDROID_JAVA_HOME || (standardHome ?? values.JAVA_HOME);
  const selected = { ...values };
  if (!home) return selected;
  const pathKey = Object.keys(values).find(
    (key) => key.toLowerCase() === 'path',
  );
  const currentPath = pathKey ? values[pathKey] : '';
  for (const key of Object.keys(selected)) {
    if (key.toLowerCase() === 'path') delete selected[key];
  }
  selected.JAVA_HOME = home;
  selected[platform === 'win32' ? 'Path' : 'PATH'] =
    `${paths.join(home, 'bin')}${paths.delimiter}${currentPath ?? ''}`;
  return selected;
}

module.exports = {
  createAndroidJavaEnvironment,
  isSupportedAndroidJavaVersion,
};
