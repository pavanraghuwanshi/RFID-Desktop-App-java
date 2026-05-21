@echo off
setlocal
set INSTALL_DIR=%LOCALAPPDATA%\RFIDInventoryReader
set SHORTCUT=%USERPROFILE%\Desktop\RFID Inventory Reader.lnk

echo Uninstalling RFID Inventory Reader...
if exist "%SHORTCUT%" del "%SHORTCUT%"
if exist "%INSTALL_DIR%" rmdir /S /Q "%INSTALL_DIR%"

echo.
echo Uninstalled.
pause
