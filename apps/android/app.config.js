const { resolveEnvironment } = require('./config/environment.cjs');
const native = require('./native-toolchain.json');

module.exports = () => {
  const { environment, apiUrl } = resolveEnvironment(process.env);
  const suffix = environment === 'production' ? '' : `.${environment}`;
  return {
    name:
      environment === 'production' ? 'Algalyst' : `Algalyst (${environment})`,
    slug: 'algalyst',
    version: '0.1.0',
    platforms: ['android'],
    scheme:
      environment === 'production' ? 'algalyst' : `algalyst-${environment}`,
    android: {
      package: `com.algalyst.app${suffix}`,
      versionCode: 1,
      allowBackup: false,
    },
    extra: { environment, apiUrl },
    plugins: [
      ['expo-dev-client', { launchMode: 'most-recent' }],
      [
        'expo-build-properties',
        {
          android: {
            minSdkVersion: native.minSdk,
            compileSdkVersion: native.compileSdk,
            targetSdkVersion: native.targetSdk,
            buildToolsVersion: native.buildTools,
            usesCleartextTraffic: false,
          },
        },
      ],
      ['./plugins/with-android-toolchain.cjs', { environment }],
    ],
  };
};
