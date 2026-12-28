@echo off
setlocal
cd /d "%~dp0"
set "RUNTIME=java.exe"
if exist "%ProgramFiles%\Android\jdk\jdk-8.0.302.8-hotspot\jdk8u302-b08\bin\java.exe" set "RUNTIME=%ProgramFiles%\Android\jdk\jdk-8.0.302.8-hotspot\jdk8u302-b08\bin\java.exe"
where java.exe >nul 2>nul && set "RUNTIME=java.exe"
if exist "%JAVA_HOME%\bin\java.exe" set "RUNTIME=%JAVA_HOME%\bin\java.exe"
if /i "%~1"=="--check" (
    "%RUNTIME%" -version
    exit /b
)
"%RUNTIME%" -jar "GoBeyond.jar"
if errorlevel 1 (
    echo Check that Java 8 or newer is installed and GoBeyond.jar is beside this launcher.
    pause
)
endlocal
