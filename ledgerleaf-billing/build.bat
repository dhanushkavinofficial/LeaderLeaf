@echo off
cd /d "%~dp0"
if not exist build mkdir build
if not exist dist mkdir dist
javac --release 21 -encoding UTF-8 -d build src\ledgerleaf\*.java || goto failed
jar --create --file dist\ledgerleaf.jar --main-class ledgerleaf.App -C build ledgerleaf || goto failed
echo Built dist\ledgerleaf.jar
exit /b 0
:failed
pause
exit /b 1
