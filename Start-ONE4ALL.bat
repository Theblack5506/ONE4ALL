@echo off
title ONE4ALL
cd /d "%~dp0"
python -c "import aiohttp" 2>nul || python -m pip install "aiohttp>=3.10,<4"
python server.py
pause
