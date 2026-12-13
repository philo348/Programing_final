@echo off
setlocal
cd /d "%~dp0"
set "JAVACMD=java"
if exist "%JAVA_HOME%\bin\java.exe" set "JAVACMD=%JAVA_HOME%\bin\java.exe"
"%JAVACMD%" --module-path "runtime\win" --add-modules javafx.controls -cp Hospital.jar gui.Launcher
if errorlevel 1 (
 echo Harbor could not launch. Check that JAVA_HOME or PATH points to a 64-bit JDK 21 or newer.
 pause
)
