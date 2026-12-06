const { existsSync } = require('node:fs');
const path = require('node:path');

function createAndroidSdkEnvironment(
  values,
  platform = process.platform,
  exists = existsSync,
) {
  const standardHome =
    platform === 'win32' && values.LOCALAPPDATA
      ? path.win32.join(values.LOCALAPPDATA, 'Android', 'Sdk')
      : undefined;
  const home = values.ANDROID_HOME || values.ANDROID_SDK_ROOT || standardHome;
  if (!home || !exists(home)) {
    throw new Error(
      'Android SDK location not found. Install the SDK in the standard Windows location or set ANDROID_HOME to the existing SDK directory.',
    );
  }
  return { ...values, ANDROID_HOME: home };
}

module.exports = { createAndroidSdkEnvironment };
