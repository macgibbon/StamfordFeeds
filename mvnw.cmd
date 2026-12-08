@echo off
setlocal

set "PROJECT_JAVA_HOME=C:\Tools\zulu27.28.103-ca-fx-jdk27.0.0-win_x64"

if not exist "%PROJECT_JAVA_HOME%\bin\java.exe" (
  echo Required JDK not found at "%PROJECT_JAVA_HOME%".
  echo Update PROJECT_JAVA_HOME in mvnw.cmd to a local JDK 21+ install.
  exit /b 1
)

set "JAVA_HOME=%PROJECT_JAVA_HOME%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

mvn %*
set "MVN_EXIT=%ERRORLEVEL%"

endlocal & exit /b %MVN_EXIT%
