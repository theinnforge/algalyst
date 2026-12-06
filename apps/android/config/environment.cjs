function resolveEnvironment(values) {
  const environment = values.APP_ENV ?? 'development';
  if (!['development', 'test', 'production'].includes(environment)) {
    throw new Error('APP_ENV must be development, test or production.');
  }
  const rawUrl =
    values.ANDROID_API_URL ??
    (environment === 'development' ? 'http://127.0.0.1:8080' : undefined);
  if (!rawUrl)
    throw new Error('ANDROID_API_URL is required for test and production.');
  let url;
  try {
    url = new URL(rawUrl);
  } catch {
    throw new Error('ANDROID_API_URL must be an absolute HTTP(S) origin.');
  }
  if (
    !['http:', 'https:'].includes(url.protocol) ||
    (environment === 'production' && url.protocol !== 'https:') ||
    url.username ||
    url.password ||
    url.pathname !== '/' ||
    url.search ||
    url.hash
  ) {
    throw new Error(
      'ANDROID_API_URL must be an origin without credentials, path, query or fragment; production requires HTTPS.',
    );
  }
  return { environment, apiUrl: url.origin };
}

module.exports = { resolveEnvironment };
