@echo off
setlocal
cd /d "%~dp0"
if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
set "OUT=target\local-%RANDOM%"
mkdir "%OUT%"
javac --release 21 -encoding UTF-8 --module-path runtime\win --add-modules javafx.controls -d "%OUT%" @sources.txt
if errorlevel 1 goto fail
copy /y src\gui\clinic.css "%OUT%\gui\" >nul
if errorlevel 1 goto fail
jar --create --file Hospital.jar --main-class gui.Launcher -C "%OUT%" .
if errorlevel 1 goto fail
javac --release 21 -encoding UTF-8 -cp Hospital.jar -d "%OUT%" checks\IntegrationCheck.java checks\RestartCheck.java
if errorlevel 1 goto fail
java -cp "%OUT%;Hospital.jar" IntegrationCheck
if errorlevel 1 goto fail
java -cp "%OUT%;Hospital.jar" RestartCheck
if errorlevel 1 goto fail
echo Build and backend checks passed. Open Run-Windows.bat
pause
exit /b 0
:fail
echo Build or test failed. Check the messages above.
pause
exit /b 1
