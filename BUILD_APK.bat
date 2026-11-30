@echo off
setlocal
title 3R Phone - official APK (self update)
cd /d "%~dp0"
call "%~dp0_SETUP.bat"
if errorlevel 1 goto :fail
echo.
echo === Building 3R Phone ===
call gradle :phone:assembleRelease --no-daemon
if errorlevel 1 goto :fail
copy /Y "phone\build\outputs\apk\release\phone-release.apk" "%~dp03R_Phone.apk" >nul
if not exist "%~dp03R_Phone.apk" goto :fail
echo.
echo ==================================================
echo  DONE:  3R_Phone.apk   (the official build - publish this one)
echo ==================================================
echo.
choice /m "Install on your phone now with ALL permissions (needs USB debugging)"
if errorlevel 2 goto :skip
call "%~dp0INSTALL_ON_PHONE.bat"
exit /b 0
:skip
explorer /select,"%~dp03R_Phone_Direct.apk"
pause
exit /b 0
:fail
echo.
echo [ERROR] Something failed. Check your internet connection and run again.
pause
exit /b 1
