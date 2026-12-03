@echo off
title SignGlove USB Bridge (COM6 -> Website)
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File "%~dp0usb_bridge.ps1"
pause
