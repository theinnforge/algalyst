function getNativeInvocation(
  command,
  args,
  platform = process.platform,
  comspec = 'cmd.exe',
) {
  if (platform !== 'win32' || !/\.(bat|cmd)$/i.test(command))
    return { file: command, args };
  if (command !== 'gradlew.bat') throw new Error('Unsupported batch command.');
  // Only fixed Gradle tasks/options cross cmd.exe's command-string boundary.
  if (args.some((arg) => !/^[A-Za-z0-9_.:=,+/-]+$/.test(arg)))
    throw new Error('Unsupported Gradle argument.');
  return {
    file: comspec,
    args: ['/d', '/s', '/c', [command, ...args].join(' ')],
  };
}

module.exports = { getNativeInvocation };
