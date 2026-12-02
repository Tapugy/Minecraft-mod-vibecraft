@echo off
REM VibeCraft launcher - builds the mod and starts a client with it installed.
setlocal
cd /d "%~dp0"

if "%1"=="--server" (
	echo Starting VibeCraft dedicated server...
	call gradlew.bat runServer --console=plain
	goto :eof
)

echo Starting VibeCraft client...
call gradlew.bat runClient --console=plain