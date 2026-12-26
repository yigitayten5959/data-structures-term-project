@echo off
setlocal
cd /d "%~dp0"
javac -encoding UTF-8 -cp "lib\algs4.jar" -d out src\courseplanner\*.java
if errorlevel 1 (
    echo Compilation FAILED.
    exit /b 1
)
echo Compilation successful.
