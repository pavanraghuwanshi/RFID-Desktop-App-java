@echo off
setlocal
set SOURCE_DIR=%~dp0
set INSTALL_DIR=%LOCALAPPDATA%\RFIDInventoryReader

echo Installing RFID Inventory Reader...
if not exist "%INSTALL_DIR%" mkdir "%INSTALL_DIR%"
if not exist "%INSTALL_DIR%\libs" mkdir "%INSTALL_DIR%\libs"

copy /Y "%SOURCE_DIR%RFIDInventoryReader.jar" "%INSTALL_DIR%\" >nul
copy /Y "%SOURCE_DIR%app-icon.ico" "%INSTALL_DIR%\" >nul
copy /Y "%SOURCE_DIR%app-logo.ico" "%INSTALL_DIR%\" >nul
copy /Y "%SOURCE_DIR%Run RFID Inventory Reader.bat" "%INSTALL_DIR%\" >nul
copy /Y "%SOURCE_DIR%Uninstall RFID Inventory Reader.bat" "%INSTALL_DIR%\" >nul
copy /Y "%SOURCE_DIR%libs\SReaderAPI.jar" "%INSTALL_DIR%\libs\" >nul
copy /Y "%SOURCE_DIR%libs\jssc-2.9.4.jar" "%INSTALL_DIR%\libs\" >nul

powershell -NoProfile -ExecutionPolicy Bypass -Command "$shortcut=[Environment]::GetFolderPath('Desktop') + '\RFID Inventory Reader.lnk'; if(Test-Path $shortcut){Remove-Item $shortcut -Force}; $ws=New-Object -ComObject WScript.Shell; $s=$ws.CreateShortcut($shortcut); $s.TargetPath='%INSTALL_DIR%\Run RFID Inventory Reader.bat'; $s.WorkingDirectory='%INSTALL_DIR%'; $s.IconLocation='%INSTALL_DIR%\app-logo.ico'; $s.Save()"

echo.
echo Installed successfully.
echo App folder: %INSTALL_DIR%
echo Desktop shortcut: RFID Inventory Reader
pause
