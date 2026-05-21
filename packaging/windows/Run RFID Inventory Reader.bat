@echo off
set APP_DIR=%~dp0
java -jar "%APP_DIR%RFIDInventoryReader.jar"
if errorlevel 1 (
  echo.
  echo Failed to start RFID Inventory Reader.
  echo Make sure Java 11 or newer is installed.
  pause
)
