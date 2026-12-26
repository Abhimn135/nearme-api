@echo off
setlocal

set "MVN_VERSION=3.9.9"
set "WRAPPER_DIR=%USERPROFILE%\.m2\wrapper"
set "MVN_HOME=%WRAPPER_DIR%\apache-maven-%MVN_VERSION%"
set "MVN_BIN=%MVN_HOME%\bin\mvn.cmd"

if exist "%MVN_BIN%" (
    call "%MVN_BIN%" %*
    exit /b %ERRORLEVEL%
)

where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)

echo Downloading Apache Maven %MVN_VERSION% to "%MVN_HOME%"...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; New-Item -ItemType Directory -Force -Path '%WRAPPER_DIR%' | Out-Null; $zip = Join-Path $env:TEMP 'apache-maven-%MVN_VERSION%-bin.zip'; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%WRAPPER_DIR%' -Force; Remove-Item $zip -Force"

if %ERRORLEVEL% NEQ 0 (
    echo Failed to download Apache Maven %MVN_VERSION%.
    exit /b 1
)

call "%MVN_BIN%" %*
exit /b %ERRORLEVEL%
