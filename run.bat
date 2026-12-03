@echo off
chcp 65001 >nul
set PYTHONIOENCODING=utf-8
title Video Link Watcher - by Radin
cd /d "%~dp0"

echo ==========================================
echo    Video Link Watcher  -  by Radin
echo ==========================================
echo.

rem ---- 1) Check Python ----
where python >nul 2>nul
if errorlevel 1 goto nopython

rem ---- 2) Virtual environment (first run only) ----
if exist "venv\Scripts\activate.bat" goto venv_ok
echo [1/4] Creating virtual environment...
python -m venv venv
if errorlevel 1 goto fail
:venv_ok
call "venv\Scripts\activate.bat"

rem ---- 3) Install packages (first run only) ----
if exist "venv\.installed" goto pkgs_ok
echo [2/4] Installing packages, please wait...
python -m pip install --quiet --upgrade pip
python -m pip install --quiet -r requirements.txt
if errorlevel 1 goto fail
echo done> "venv\.installed"
:pkgs_ok

rem ---- 4) Find Chrome ----
set "CHROME="
if exist "%ProgramFiles%\Google\Chrome\Application\chrome.exe" set "CHROME=%ProgramFiles%\Google\Chrome\Application\chrome.exe"
if not defined CHROME if exist "%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe" set "CHROME=%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe"
if not defined CHROME if exist "%LocalAppData%\Google\Chrome\Application\chrome.exe" set "CHROME=%LocalAppData%\Google\Chrome\Application\chrome.exe"
if not defined CHROME goto nochrome

echo [3/4] Starting Chrome in debug mode...
start "" "%CHROME%" --remote-debugging-port=9222 --user-data-dir="C:\chrome-debug"
timeout /t 4 >nul

rem ---- 5) Run the script ----
echo [4/4] Running watch_video.py ...
echo.
python watch_video.py
goto end

:nopython
echo [ERROR] Python was not found.
echo Install it from python.org and tick "Add python.exe to PATH".
goto end

:nochrome
echo [ERROR] Google Chrome was not found in the default folders.
goto end

:fail
echo [ERROR] Setup failed. Check your internet connection and try again.

:end
echo.
pause
