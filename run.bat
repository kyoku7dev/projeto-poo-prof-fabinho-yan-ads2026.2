@echo off
call compile.bat
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp "out;lib\mysql-connector-java-5.1.49.jar" com.competicoes.Main
