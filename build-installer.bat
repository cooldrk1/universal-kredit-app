@echo off
rem Builds dist\UniversalKredit-2.0.0.exe
rem Needs JDK 25 (jpackage) and WiX Toolset 3.14 with its bin folder in PATH.
setlocal
cd /d "%~dp0"

where jpackage >nul 2>nul || (echo jpackage not found: add the JDK 25 bin folder to PATH. & exit /b 1)
where candle >nul 2>nul || (echo WiX not found: install WiX 3.14 and add its bin folder to PATH. & exit /b 1)

call mvnw.cmd -B clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target\libs || exit /b 1
copy /y target\universal-kredit-2.0.0.jar target\libs\ >nul || exit /b 1
xcopy /e /i /y /q app target\libs\app >nul || exit /b 1
xcopy /e /i /y /q staff target\libs\staff >nul || exit /b 1
if exist dist rmdir /s /q dist

jpackage --type exe --name UniversalKredit --app-version 2.0.0 ^
  --vendor "Nikolai Pyankov" --description "Universal Kredit: staff site and server for the phone app" ^
  --input target\libs --main-jar universal-kredit-2.0.0.jar ^
  --main-class kg.ucredit.Launcher ^
  --java-options --enable-native-access=ALL-UNNAMED ^
  --java-options "-Dweb.root=$APPDIR" ^
  --icon src\main\resources\app.ico --dest dist ^
  --win-shortcut --win-menu --win-dir-chooser ^
  --win-upgrade-uuid 6c0b7a52-3d1e-4f7a-9a55-2f1f0c8e4b17 || exit /b 1

echo Done: dist\UniversalKredit-2.0.0.exe
