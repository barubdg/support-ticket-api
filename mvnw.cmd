@echo off
setlocal
set "MAVEN_VERSION=3.9.11"
if "%MAVEN_USER_HOME%"=="" (
  set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
)
set "MAVEN_HOME=%MAVEN_USER_HOME%\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MAVEN_BIN=%MAVEN_HOME%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd"
if not exist "%MAVEN_BIN%" (
  if not exist "%MAVEN_HOME%" mkdir "%MAVEN_HOME%"
  set "MAVEN_ZIP=%MAVEN_HOME%\apache-maven-%MAVEN_VERSION%-bin.zip"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%MAVEN_HOME%\apache-maven-%MAVEN_VERSION%-bin.zip'; Expand-Archive -LiteralPath '%MAVEN_HOME%\apache-maven-%MAVEN_VERSION%-bin.zip' -DestinationPath '%MAVEN_HOME%' -Force"
  if errorlevel 1 exit /b 1
  del "%MAVEN_ZIP%"
)
call "%MAVEN_BIN%" %*
exit /b %ERRORLEVEL%
