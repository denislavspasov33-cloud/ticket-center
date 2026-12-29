@echo off
chcp 65001 >nul
cd /d "%~dp0"
rem Java и PostgreSQL не отварят папка, чието име не се побира в кодовата таблица на Windows.
set "APP_DIR=%~dp0"
powershell -NoProfile -Command "$e=[Text.Encoding]::Default; if ($e.GetString($e.GetBytes($env:APP_DIR)) -cne $env:APP_DIR) { exit 1 }"
if errorlevel 1 (
  echo Пътят до тази папка съдържа кирилица и програмата няма да тръгне оттук.
  echo Преместете папката ticket-center например в C:\ и пуснете start.cmd отново.
  pause
  exit /b 1
)
set "JDK21="
for /d %%d in (
  "%USERPROFILE%\.jdks\*21*"
  "%ProgramFiles%\Java\jdk-21*"
  "%ProgramFiles%\Eclipse Adoptium\jdk-21*"
  "%ProgramFiles%\Microsoft\jdk-21*"
  "%ProgramFiles%\Amazon Corretto\jdk21*"
  "%ProgramFiles%\Zulu\zulu-21*"
  "%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-21*"
) do if exist "%%~d\bin\javac.exe" set "JDK21=%%~d"
if defined JDK21 set "JAVA_HOME=%JDK21%"
if not defined JAVA_HOME (
  echo Не намирам JDK 21. Инсталирайте го от https://adoptium.net и пуснете файла отново.
  pause
  exit /b 1
)
echo Билетен център - вградена база и демонстрационни данни
echo Когато видите "Started TicketCenterApplication", отворете http://localhost:9000
echo За спиране натиснете Ctrl+C.
call "%~dp0mvnw.cmd" -q spring-boot:run "-Dspring-boot.run.profiles=local"
pause
