@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1 || (echo Instale JDK 25 e configure PATH. & pause & exit /b 1)
java -version
if exist gradlew.bat (
  call gradlew.bat build
) else (
  where gradle >nul 2>&1 || (echo Instale Gradle 9.2.1 ou copie o wrapper oficial conforme README. & pause & exit /b 1)
  call gradle build
)
if errorlevel 1 (echo Falha de compilacao. & pause & exit /b 1)
echo JAR em build\libs
pause
