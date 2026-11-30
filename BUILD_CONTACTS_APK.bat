@echo off
setlocal
title 3R Contacts - APK builder
cd /d "%~dp0"
call "%~dp0_SETUP.bat"
if errorlevel 1 goto :fail
echo.
echo === Building 3R Contacts ===
call gradle :contacts:assembleRelease --no-daemon
if errorlevel 1 goto :fail
copy /Y "contacts\build\outputs\apk\release\contacts-release.apk" "%~dp03R_Contacts.apk" >nul
if not exist "%~dp03R_Contacts.apk" goto :fail
echo.
echo ==================================================
echo  DONE:  3R_Contacts.apk
echo ==================================================
echo.
choice /m "Install on your phone now (needs USB debugging)"
if errorlevel 2 goto :skip
call "%~dp0INSTALL_CONTACTS_ON_PHONE.bat"
exit /b 0
:skip
explorer /select,"%~dp03R_Contacts.apk"
pause
exit /b 0
:fail
echo.
echo [ERROR] Something failed. Check your internet connection and run again.
pause
exit /b 1
