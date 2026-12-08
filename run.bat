@echo off
javac ReverseRush.java
if errorlevel 1 (
    pause
    exit /b 1
)
java ReverseRush
pause
