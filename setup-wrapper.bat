@echo off
setlocal
cd /d "%~dp0"
if exist "gradle\wrapper\gradle-wrapper.jar" (
  echo Gradle wrapper already present.
  exit /b 0
)
echo Downloading OFFICIAL Gradle 9.1.0 wrapper from github.com/gradle/gradle ...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/v9.1.0/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle/wrapper/gradle-wrapper.jar'"
if errorlevel 1 (
  echo Download failed. Check your Internet connection.
  exit /b 1
)
echo Wrapper installed successfully.
exit /b 0
