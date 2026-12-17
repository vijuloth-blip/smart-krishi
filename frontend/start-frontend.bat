@echo off
cd /d "%~dp0"
echo Starting SMART KRISHI Node.js Frontend...
if not exist node_modules (
    echo Installing Express dependencies...
    call npm.cmd install
)
call npm.cmd start
pause
