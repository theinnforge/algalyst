const {
  withDangerousMod,
  withAndroidManifest,
  withGradleProperties,
  AndroidConfig,
} = require('expo/config-plugins');
const { readFile, writeFile, mkdir } = require('node:fs/promises');
const { join } = require('node:path');
const native = require('../native-toolchain.json');
const { configureWrapper } = require('../config/gradle-wrapper.cjs');

module.exports = (config, { environment }) => {
  config = withGradleProperties(config, (mod) => {
    mod.modResults = mod.modResults.filter(
      (item) => item.key !== 'android.cmakeVersion',
    );
    mod.modResults.push({
      type: 'property',
      key: 'android.cmakeVersion',
      value: native.cmake,
    });
    return mod;
  });
  config = withAndroidManifest(config, (mod) => {
    const application = mod.modResults.manifest.application?.[0];
    if (!application)
      throw new Error('Android application manifest is missing.');
    application.$['android:usesCleartextTraffic'] = 'false';
    return mod;
  });
  return withDangerousMod(config, [
    'android',
    async (mod) => {
      const root = mod.modRequest.platformProjectRoot;
      const wrapper = join(root, 'gradle/wrapper/gradle-wrapper.properties');
      const contents = await readFile(wrapper, 'utf8');
      await writeFile(wrapper, configureWrapper(contents));
      // Release inherits the main manifest's denial. Only non-production debug
      // variants allow local HTTP, including Metro and USB-reversed endpoints.
      for (const variant of ['debug', 'debugOptimized']) {
        const directory = join(root, 'app/src', variant);
        await mkdir(directory, { recursive: true });
        const path = join(directory, 'AndroidManifest.xml');
        let manifest;
        try {
          manifest =
            await AndroidConfig.Manifest.readAndroidManifestAsync(path);
        } catch (error) {
          if (error.code !== 'ENOENT') throw error;
          manifest = {
            manifest: {
              $: {
                'xmlns:android': 'http://schemas.android.com/apk/res/android',
              },
              application: [{ $: {} }],
            },
          };
        }
        manifest.manifest.$['xmlns:tools'] = 'http://schemas.android.com/tools';
        const application = manifest.manifest.application?.[0];
        if (!application)
          throw new Error('Debug application manifest is missing.');
        application.$['android:usesCleartextTraffic'] = String(
          environment !== 'production',
        );
        const replacements = new Set(
          (application.$['tools:replace'] ?? '').split(',').filter(Boolean),
        );
        replacements.add('android:usesCleartextTraffic');
        application.$['tools:replace'] = [...replacements].join(',');
        await AndroidConfig.Manifest.writeAndroidManifestAsync(path, manifest);
      }
      return mod;
    },
  ]);
};
