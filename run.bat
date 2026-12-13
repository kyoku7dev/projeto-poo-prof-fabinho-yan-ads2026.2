@echo off
call compile.bat
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp "out;lib\mysql-connector-j-8.4.0.jar" com.competicoes.Main
