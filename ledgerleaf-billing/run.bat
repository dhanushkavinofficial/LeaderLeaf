@echo off
cd /d "%~dp0"
java -jar dist\ledgerleaf.jar
if errorlevel 1 pause
