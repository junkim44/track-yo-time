@echo off
REM rebuild the deployable jar after code or audio changes
REM close the app first if it is running, or the jar will be locked
REM
REM JDK and driver locations are auto-detected. To override, set either
REM before running:  set JDK_HOME=C:\path\to\jdk   set DRIVER=C:\path\to\driver.jar

setlocal enabledelayedexpansion
cd /d "%~dp0"

echo === locating JDK ===
REM a usable toolchain needs BOTH javac.exe and jar.exe. IntelliJ's bundled
REM runtime (jbr) ships javac but no jar, so it is deliberately rejected here.
set "JDK="
if defined JDK_HOME call :trydir "%JDK_HOME%\bin"
if defined JAVA_HOME call :trydir "%JAVA_HOME%\bin"
for /f "delims=" %%i in ('where javac 2^>nul') do call :trydir "%%~dpi"
for %%R in ("%USERPROFILE%\.jdks" "C:\Program Files\Java" "C:\Program Files\Eclipse Adoptium" "C:\Program Files\Microsoft" "C:\Program Files\Amazon Corretto" "C:\Program Files\Zulu") do (
  if exist %%~R for /f "delims=" %%D in ('dir /b /ad /o-n %%R 2^>nul') do call :trydir "%%~R\%%D\bin"
)
if not defined JDK (
  echo.
  echo ERROR: no usable JDK found ^(need both javac.exe and jar.exe^).
  echo.
  echo   NOTE: installing IntelliJ is not enough. Its bundled runtime
  echo   ^(...\IntelliJ IDEA\jbr^) has javac but no jar.exe, so it cannot
  echo   build the deployable jar. Install a real JDK:
  echo.
  echo     winget install EclipseAdoptium.Temurin.21.JDK
  echo.
  echo   Then open a NEW terminal and re-run this script.
  echo.
  pause & exit /b 1
)
echo     using %JDK%

echo === locating MariaDB JDBC driver ===
if defined DRIVER if not exist "%DRIVER%" set "DRIVER="
if not defined DRIVER for %%F in ("lib\mariadb-java-client-*.jar") do set "DRIVER=%CD%\lib\%%~nxF"
if not defined DRIVER for %%F in ("%USERPROFILE%\Downloads\mariadb-java-client-*.jar") do set "DRIVER=%USERPROFILE%\Downloads\%%~nxF"
if not defined DRIVER (
  echo.
  echo ERROR: MariaDB JDBC driver jar not found.
  echo The MariaDB *server* installer is not the same thing - you need the Java client jar.
  echo.
  echo   Download mariadb-java-client-3.5.8.jar from
  echo     https://mariadb.com/downloads/connectors/connectors-data-access/java8-connector/
  echo   and put it in:  %CD%\lib\
  echo.
  pause & exit /b 1
)
echo     using %DRIVER%

echo === closing any running app ===
taskkill /f /im javaw.exe >nul 2>&1

echo === compiling ===
if exist build rmdir /s /q build
mkdir build
"%JDK%\javac.exe" -cp "%DRIVER%" -d build src\*.java
if errorlevel 1 ( echo COMPILE FAILED & pause & exit /b 1 )

echo === embedding icon ===
REM PNGs go inside the jar so the app can set its taskbar / alt-tab icon
if exist "icon\icon-*.png" (
  mkdir build\icons
  copy /y icon\icon-*.png build\icons\ >nul
) else (
  echo     no icon\icon-*.png yet - app will use the default java icon
)

echo === bundling driver ===
cd build
"%JDK%\jar.exe" xf "%DRIVER%"
if errorlevel 1 ( cd .. & echo DRIVER UNPACK FAILED & pause & exit /b 1 )
del /q META-INF\*.SF META-INF\*.RSA META-INF\*.DSA >nul 2>&1
cd ..

echo === building jar ===
if not exist dist mkdir dist
cd build
"%JDK%\jar.exe" cfe "..\dist\TrackYoTime.jar" Main .
if errorlevel 1 ( cd .. & echo JAR FAILED & pause & exit /b 1 )
cd ..

echo === syncing audio ===
if not exist dist\audio mkdir dist\audio
copy /y audio\*.wav dist\audio\ >nul 2>&1

echo === syncing icon ===
if exist icon\TrackYoTime.ico (
  copy /y icon\TrackYoTime.ico dist\TrackYoTime.ico >nul
) else (
  echo     no icon\TrackYoTime.ico yet - shortcut will use the default javaw icon
)

echo === writing launcher ===
> dist\TrackYoTime.bat echo @echo off
>>dist\TrackYoTime.bat echo cd /d "%%~dp0"
>>dist\TrackYoTime.bat echo start "" "%JDK%\javaw.exe" -jar "%%~dp0TrackYoTime.jar"

echo.
echo DONE. Launch with dist\TrackYoTime.bat
pause
exit /b 0

REM ---- accept a bin dir only if it holds a complete toolchain ----
:trydir
if defined JDK exit /b
set "_c=%~1"
if "%_c:~-1%"=="\" set "_c=%_c:~0,-1%"
if not exist "%_c%\javac.exe" exit /b
if not exist "%_c%\jar.exe" exit /b
set "JDK=%_c%"
exit /b
