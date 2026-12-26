@echo off
rem Builds dist\UniversalKredit3-3.1.0.exe
rem Its own name and upgrade id: installs next to version 2, not over it.
rem Needs JDK 25 (jpackage) and WiX Toolset 3.14 with its bin folder in PATH.
setlocal
cd /d "%~dp0"

where jpackage >nul 2>nul || (echo jpackage not found: add the JDK 25 bin folder to PATH. & exit /b 1)
where candle >nul 2>nul || (echo WiX not found: install WiX 3.14 and add its bin folder to PATH. & exit /b 1)

call mvnw.cmd -B clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target\libs || exit /b 1
copy /y target\universal-kredit-3.1.0.jar target\libs\ >nul || exit /b 1
xcopy /e /i /y /q app target\libs\app >nul || exit /b 1
xcopy /e /i /y /q staff target\libs\staff >nul || exit /b 1
if exist dist rmdir /s /q dist

jpackage --type exe --name UniversalKredit3 --app-version 3.1.0 ^
  --vendor "Nikolai Pyankov" --description "Universal Kredit: staff site and server for the phone app" ^
  --input target\libs --main-jar universal-kredit-3.1.0.jar ^
  --main-class kg.ucredit.Launcher ^
  --java-options --enable-native-access=ALL-UNNAMED ^
  --java-options "-Dweb.root=$APPDIR" ^
  --icon src\main\resources\app.ico --dest dist ^
  --win-shortcut --win-menu --win-dir-chooser ^
  --win-upgrade-uuid b1d4c0e6-58f2-4b0e-9c37-7a2e61d95f03 || exit /b 1

echo Done: dist\UniversalKredit3-3.1.0.exe
