const native = require('../native-toolchain.json');

function configureWrapper(contents) {
  if (!/^distributionUrl=.*$/m.test(contents)) {
    throw new Error('Gradle wrapper distributionUrl is missing.');
  }
  const configured = contents.replace(
    /^distributionUrl=[^\r\n]*/m,
    `distributionUrl=https\\://services.gradle.org/distributions/gradle-${native.gradle}-bin.zip`,
  );
  const timeout = `networkTimeout=${native.downloadTimeoutMs}`;
  if (/^networkTimeout=/m.test(configured)) {
    return configured.replace(/^networkTimeout=[^\r\n]*/gm, timeout);
  }
  const newline = configured.includes('\r\n') ? '\r\n' : '\n';
  return `${configured}${configured.endsWith('\n') ? '' : newline}${timeout}${newline}`;
}

module.exports = { configureWrapper };
