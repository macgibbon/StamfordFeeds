@echo off
setlocal EnableDelayedExpansion

set "PROJECT_JAVA_HOME=C:\Tools\zulu27.28.103-ca-fx-jdk27.0.0-win_x64"

if exist "%PROJECT_JAVA_HOME%\bin\java.exe" (
  set "JAVA_HOME=%PROJECT_JAVA_HOME%"
  set "PATH=%JAVA_HOME%\bin;%PATH%"
)

set "SCRIPT_DIR=%~dp0"
set "WRAPPER_DIR=%USERPROFILE%\.m2\wrapper\dists"
set "MAVEN_VERSION=3.9.9"
set "MAVEN_HOME=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%"
set "MAVEN_CMD=%MAVEN_HOME%\bin\mvn.cmd"
set "MAVEN_ZIP=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%-bin.zip"

if not exist "%MAVEN_CMD%" (
  if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"
  echo Downloading Apache Maven %MAVEN_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $url='https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip'; Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile '!MAVEN_ZIP!'; Expand-Archive -Path '!MAVEN_ZIP!' -DestinationPath '!WRAPPER_DIR!' -Force"
  if errorlevel 1 (
    echo Failed to download or extract Maven. Ensure network access is available.
    exit /b 1
  )
)

"%MAVEN_CMD%" %*
set "MVN_EXIT=%ERRORLEVEL%"

endlocal & exit /b %MVN_EXIT%
