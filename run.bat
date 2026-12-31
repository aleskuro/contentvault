@echo off
rem Compiles and starts Content Vault. Needs a JDK, version 17 or newer. Arguments are passed on to Java.
setlocal
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    echo Install a JDK, version 17 or newer, and make sure "javac" is on the PATH.
    pause
    exit /b 1
)
if not exist build\run mkdir build\run
javac --release 17 -encoding UTF-8 -d build\run -cp "lib\*" -sourcepath src src\com\contentvault\Main.java || (pause & exit /b 1)
java --enable-native-access=ALL-UNNAMED %* -cp "build\run;src;lib\*" com.contentvault.Main
