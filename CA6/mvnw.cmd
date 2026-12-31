@echo off
setlocal
set "MAVEN_VERSION=3.9.9"
set "MAVEN_DIST=apache-maven-%MAVEN_VERSION%"
set "MAVEN_CACHE=%USERPROFILE%\.m2\wrapper\dists"
set "MAVEN_HOME=%MAVEN_CACHE%\%MAVEN_DIST%"
set "MAVEN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/%MAVEN_DIST%-bin.zip"

if exist "%MAVEN_HOME%\bin\mvn.cmd" goto run_maven

echo Downloading Apache Maven %MAVEN_VERSION%...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; $cache = Join-Path $env:USERPROFILE '.m2\wrapper\dists'; New-Item -ItemType Directory -Force -Path $cache | Out-Null; $zip = Join-Path $env:TEMP 'apache-maven-%MAVEN_VERSION%-bin.zip'; Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $cache -Force; Remove-Item $zip -Force"
if errorlevel 1 exit /b %ERRORLEVEL%

:run_maven
call "%MAVEN_HOME%\bin\mvn.cmd" -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
