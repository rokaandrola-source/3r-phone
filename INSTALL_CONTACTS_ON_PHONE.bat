@echo off
setlocal
cd /d "%~dp0"
title 3R Contacts - install + grant permissions
set "ADB=%~dp0tools\sdk\platform-tools\adb.exe"
set "P=com.r3.contacts"
if not exist "%ADB%" ( echo adb not found. Run BUILD_CONTACTS_APK.bat first. & pause & exit /b 1 )
if not exist "%~dp03R_Contacts.apk" ( echo 3R_Contacts.apk not found. Run BUILD_CONTACTS_APK.bat first. & pause & exit /b 1 )
echo.
echo On the phone: Settings ^> About phone ^> tap "Build number" 7 times
echo Then Settings ^> System ^> Developer options ^> turn ON "USB debugging"
echo Connect the phone with USB and tap ALLOW on the popup.
echo.
pause
"%ADB%" start-server
"%ADB%" devices
echo [1/3] Installing...
"%ADB%" install -r -g "%~dp03R_Contacts.apk"
if errorlevel 1 ( echo Install failed. & pause & exit /b 1 )
echo [2/3] Granting permissions...
for %%X in (READ_CONTACTS WRITE_CONTACTS CALL_PHONE) do "%ADB%" shell pm grant %P% android.permission.%%X
"%ADB%" shell appops set %P% ACCESS_RESTRICTED_SETTINGS allow
"%ADB%" shell appops set %P% REQUEST_INSTALL_PACKAGES allow
echo [3/3] Opening 3R Contacts...
"%ADB%" shell am start -n %P%/com.r3.contacts.ContactsActivity
echo.
echo ==================================================
echo  DONE - 3R Contacts is installed
echo ==================================================
pause
