@echo off
javac library/*.java
if errorlevel 1 pause & exit /b
java library.Main
