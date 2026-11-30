@echo off
setlocal
cd /d "%~dp0"
title 3R Phone - install + grant everything
set "ADB=%~dp0tools\sdk\platform-tools\adb.exe"
set "P=com.r3.phone.direct"

if not exist "%ADB%" ( echo adb not found. Run BUILD_APK.bat first. & pause & exit /b 1 )
if not exist "%~dp03R_Phone.apk" ( echo 3R_Phone.apk not found. Run BUILD_APK.bat first. & pause & exit /b 1 )

echo.
echo On the phone: Settings ^> About phone ^> tap "Build number" 7 times
echo Then Settings ^> System ^> Developer options ^> turn ON "USB debugging"
echo (also ON "Install via USB" / "USB debugging (Security settings)" if you see them)
echo Connect the phone with USB and tap ALLOW on the popup.
echo.
pause
"%ADB%" start-server
"%ADB%" devices
echo.

echo [1/3] Installing...
"%ADB%" install -r -g "%~dp03R_Phone.apk"
if errorlevel 1 ( echo Install failed. & pause & exit /b 1 )

echo [2/3] Granting every permission + special access...
for %%X in (WRITE_CONTACTS READ_CONTACTS WRITE_CALL_LOG READ_CALL_LOG CALL_PHONE READ_PHONE_STATE ANSWER_PHONE_CALLS POST_NOTIFICATIONS) do "%ADB%" shell pm grant %P% android.permission.%%X
"%ADB%" shell appops set %P% ACCESS_RESTRICTED_SETTINGS allow
"%ADB%" shell appops set %P% SYSTEM_ALERT_WINDOW allow
"%ADB%" shell appops set %P% USE_FULL_SCREEN_INTENT allow
"%ADB%" shell appops set %P% REQUEST_INSTALL_PACKAGES allow
"%ADB%" shell appops set %P% RUN_ANY_IN_BACKGROUND allow
"%ADB%" shell dumpsys deviceidle whitelist +%P%

echo [3/3] Setting 3R Phone as the default Phone app...
"%ADB%" shell cmd role add-role-holder --user 0 android.app.role.DIALER %P%
"%ADB%" shell am start -n %P%/com.r3.phone.DialerActivity

echo.
echo ==================================================
echo  DONE - 3R Phone (personal) installed with everything on
echo ==================================================
pause
