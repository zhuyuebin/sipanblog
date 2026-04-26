@echo off
echo Starting Sipan Blog Frontend...
echo.

cd /d %~dp0

echo Installing dependencies...
call npm install

echo.
echo Starting development server...
call npm run dev

pause
