@echo off
REM Go to the folder of this file
cd /d "%~dp0"
REM Compile the code. Stop if there is an error
javac Main.java || (pause & exit /b)
REM Run the program
java Main
pause
