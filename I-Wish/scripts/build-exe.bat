@echo off
setlocal
pushd "%~dp0.."

set "JAR_PATH=Server\target\iwish-server.jar"
set "INPUT_DIR=Server\target\jpackage-input"
set "DIST_DIR=Server\target\dist"

if not exist "%JAR_PATH%" (
    echo Shaded JAR not found at %JAR_PATH%. Run mvn clean package first.
    popd
    exit /b 1
)

if exist "%INPUT_DIR%" rmdir /s /q "%INPUT_DIR%"
if exist "%DIST_DIR%\iwish-server" rmdir /s /q "%DIST_DIR%\iwish-server"
mkdir "%INPUT_DIR%"
if not exist "%DIST_DIR%" mkdir "%DIST_DIR%"
copy /y "%JAR_PATH%" "%INPUT_DIR%\iwish-server.jar" >nul

jpackage ^
  --type app-image ^
  --name iwish-server ^
  --input "%INPUT_DIR%" ^
  --main-jar iwish-server.jar ^
  --main-class iwish.server.ServerLauncher ^
  --dest "%DIST_DIR%"

if errorlevel 1 (
    echo jpackage failed.
    popd
    exit /b 1
)

rem Windows installer variant (requires WiX Toolset 3.x+ on PATH):
rem jpackage ^
rem   --type exe ^
rem   --name iwish-server ^
rem   --input "%INPUT_DIR%" ^
rem   --main-jar iwish-server.jar ^
rem   --main-class iwish.server.ServerLauncher ^
rem   --dest "%DIST_DIR%" ^
rem   --win-dir-chooser ^
rem   --win-menu ^
rem   --win-shortcut

echo Built %DIST_DIR%\iwish-server\iwish-server.exe
popd
endlocal
