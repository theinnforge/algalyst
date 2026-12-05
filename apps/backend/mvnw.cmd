@echo off
setlocal
set "PROJECT_DIR=%~dp0"
set "JAVA_CMD=java"
if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
"%JAVA_CMD%" -version >nul 2>&1
if errorlevel 1 (
  echo Java is unavailable. Install the JDK pinned in .java-version and set JAVA_HOME. 1>&2
  exit /b 1
)
set "WRAPPER_JAR=%PROJECT_DIR%.mvn\wrapper\maven-wrapper.jar"
if exist "%WRAPPER_JAR%" (
  for %%F in ("%WRAPPER_JAR%") do if %%~zF EQU 0 del /q "%WRAPPER_JAR%"
)
if not exist "%WRAPPER_JAR%" (
  powershell -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; $wrapper=$env:WRAPPER_JAR; $temporary=$wrapper+'.download'; try { $p=Get-Content -LiteralPath (Join-Path $env:PROJECT_DIR '.mvn\wrapper\maven-wrapper.properties') -Raw | ConvertFrom-StringData; Invoke-WebRequest -Uri $p.wrapperUrl -OutFile $temporary; if ((Get-Item -LiteralPath $temporary).Length -eq 0) { throw 'The Maven Wrapper download was empty.' }; Move-Item -LiteralPath $temporary -Destination $wrapper -Force } finally { if (Test-Path -LiteralPath $temporary) { Remove-Item -LiteralPath $temporary -Force } }; exit 0"
  if errorlevel 1 exit /b 1
)
cd /d "%PROJECT_DIR%"
"%JAVA_CMD%" "-Dmaven.multiModuleProjectDirectory=%CD%" -classpath ".mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
