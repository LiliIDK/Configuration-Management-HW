@echo off
setlocal
if "%~1"=="" (
  echo Usage: run.bat ^<input-file^> 1>&2
  exit /b 2
)
call mvn -q package
if errorlevel 1 exit /b 1
java -jar target\config-tool.jar --input "%~1"
exit /b %errorlevel%
