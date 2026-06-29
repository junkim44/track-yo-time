@echo off
REM rebuild the deployable jar after code or audio changes
REM close the app first if it is running, or the jar will be locked

setlocal
set JDK=C:\Users\Pivital\.jdks\openjdk-26.0.1\bin
set DRIVER=C:\Users\Pivital\Downloads\mariadb-java-client-3.5.8.jar
cd /d "%~dp0"

echo === closing any running app ===
taskkill /f /im javaw.exe >nul 2>&1

echo === compiling ===
if exist build rmdir /s /q build
mkdir build
"%JDK%\javac.exe" -cp "%DRIVER%" -d build src\*.java
if errorlevel 1 ( echo COMPILE FAILED & pause & exit /b 1 )

echo === bundling driver ===
cd build
"%JDK%\jar.exe" xf "%DRIVER%"
del /q META-INF\*.SF META-INF\*.RSA META-INF\*.DSA >nul 2>&1

echo === building jar ===
"%JDK%\jar.exe" cfe "..\dist\TrackYoTime.jar" Main .
cd ..

echo === syncing audio ===
if not exist dist\audio mkdir dist\audio
copy /y audio\*.wav dist\audio\ >nul

echo.
echo DONE. Launch with dist\TrackYoTime.bat
pause
