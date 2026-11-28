@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Java\latest\jdk-25\bin\javac.exe" set "JAVA_HOME=%ProgramFiles%\Java\latest\jdk-25"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
call mvn -q -ntp package
if errorlevel 1 exit /b 1
java --enable-native-access=ALL-UNNAMED -cp "build\desktop\classes;build\desktop\dependency\*" TripDesktop %*
exit /b %ERRORLEVEL%
