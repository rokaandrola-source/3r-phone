@echo off
rem Downloads JDK 17 + Gradle 8.11.1 + Android SDK 36 once, and creates the signing key once.
rem (called by the BUILD_* files - no setlocal here so the variables stay set)
cd /d "%~dp0"
set "T=%~dp0tools"
set "PS=powershell -NoProfile -ExecutionPolicy Bypass -Command"
set "TLS=[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $ProgressPreference='SilentlyContinue';"
if not exist "%T%" mkdir "%T%"

echo.
echo === [1/5] JDK 17 ===
if not exist "%T%\jdk\bin\java.exe" (
  %PS% "%TLS% Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile 'tools\jdk.zip'"
  if errorlevel 1 exit /b 1
  %PS% "Expand-Archive -Force 'tools\jdk.zip' 'tools\jdk_tmp'; $d=(Get-ChildItem 'tools\jdk_tmp' -Directory | Select-Object -First 1).FullName; Move-Item $d 'tools\jdk'; Remove-Item 'tools\jdk_tmp' -Recurse -Force; Remove-Item 'tools\jdk.zip'"
  if errorlevel 1 exit /b 1
) else echo already installed

echo.
echo === [2/5] Gradle 8.11.1 ===
if not exist "%T%\gradle\bin\gradle.bat" (
  %PS% "%TLS% Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-8.11.1-bin.zip' -OutFile 'tools\gradle.zip'"
  if errorlevel 1 exit /b 1
  %PS% "Expand-Archive -Force 'tools\gradle.zip' 'tools\gradle_tmp'; $d=(Get-ChildItem 'tools\gradle_tmp' -Directory | Select-Object -First 1).FullName; Move-Item $d 'tools\gradle'; Remove-Item 'tools\gradle_tmp' -Recurse -Force; Remove-Item 'tools\gradle.zip'"
  if errorlevel 1 exit /b 1
) else echo already installed

echo.
echo === [3/5] Android SDK command-line tools ===
if not exist "%T%\sdk\cmdline-tools\latest\bin\sdkmanager.bat" (
  %PS% "%TLS% Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' -OutFile 'tools\cmdtools.zip'"
  if errorlevel 1 exit /b 1
  %PS% "Expand-Archive -Force 'tools\cmdtools.zip' 'tools\cmd_tmp'; New-Item -ItemType Directory -Force 'tools\sdk\cmdline-tools' | Out-Null; Move-Item 'tools\cmd_tmp\cmdline-tools' 'tools\sdk\cmdline-tools\latest'; Remove-Item 'tools\cmd_tmp' -Recurse -Force; Remove-Item 'tools\cmdtools.zip'"
  if errorlevel 1 exit /b 1
) else echo already installed

set "JAVA_HOME=%T%\jdk"
set "ANDROID_HOME=%T%\sdk"
set "ANDROID_SDK_ROOT=%T%\sdk"
set "PATH=%JAVA_HOME%\bin;%T%\gradle\bin;%ANDROID_HOME%\cmdline-tools\latest\bin;%PATH%"

echo.
echo === [4/5] Android SDK packages (platform 36, build-tools 35) ===
(for /l %%i in (1,1,40) do @echo y) | call sdkmanager --licenses >nul
call sdkmanager "platform-tools" "platforms;android-36" "build-tools;35.0.0"
if errorlevel 1 exit /b 1

echo.
echo === [5/5] Signing key ===
if not exist "%~dp0keystore\r3phone.jks" (
  mkdir "%~dp0keystore" 2>nul
  "%JAVA_HOME%\bin\keytool.exe" -genkeypair -keystore "%~dp0keystore\r3phone.jks" -storepass CHANGE_ME_LOCAL_DEV_PASS -keypass CHANGE_ME_LOCAL_DEV_PASS -alias r3phone -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=3R Phone, O=3R, C=EG"
  if errorlevel 1 exit /b 1
  echo.
  echo  !!  The key was created in the "keystore" folder. BACK IT UP and never lose it:
  echo  !!  every future update of the app must be signed with this same key.
) else echo key already exists
exit /b 0
