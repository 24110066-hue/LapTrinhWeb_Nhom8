@echo off
cd /d "%~dp0"
echo Thiet lap ten mien local pcstore.vn. Can quyen Administrator.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Set-PCStoreHost.ps1"
if errorlevel 1 (
  echo Cai dat chua thanh cong. Bam chuot phai file nay, chon Run as administrator.
  pause
  exit /b 1
)
echo Dia chi website: http://pcstore.vn:8080
pause
