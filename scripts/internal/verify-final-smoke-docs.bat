@echo off
setlocal
cd /d "%~dp0\..\.."

set GUIDE=docs\testeo\SMOKE_FINAL_RC_LOCAL.md
set REPORT=docs\testeo\reportes\REPORTE_SMOKE_FINAL_RC_LOCAL.md
set UI_GUIDE=docs\testeo\UI_SMOKE_MINIMO_EJECUTABLE.md
set UI_REPORT=docs\testeo\reportes\REPORTE_SMOKE_UI_MINIMO.md
set RC_GUIDE=docs\testeo\INSTALABLE_WINDOWS_RC_GUIA.md
set RC_REPORT=docs\testeo\reportes\REPORTE_INSTALABLE_WINDOWS_RC.md
set RELEASE_DOC=docs\release\RELEASE_CANDIDATE_0_0_1.md
set LIMITS=docs\release\LIMITACIONES_CONOCIDAS_0_0_1.md
set UX_GUIDE=docs\tandas\SMOKE_UX_REGRESION_VISUAL_TANDA_014.md
set UX_REPORT=docs\tandas\REPORTE_SMOKE_UX_VISUAL_TANDA_014.md

echo == Domain Model Studio :: verificar documentos smoke final RC ==
echo Directorio: %CD%
echo.

for %%F in ("%GUIDE%" "%REPORT%" "%UI_GUIDE%" "%UI_REPORT%" "%RC_GUIDE%" "%RC_REPORT%" "%RELEASE_DOC%" "%LIMITS%" "%UX_GUIDE%" "%UX_REPORT%") do (
  if not exist "%%~fF" (
    echo Error: falta documento o reporte requerido para smoke final RC:
    echo %%~fF
    exit /b 1
  )
)

findstr /c:"No aprobado" "%REPORT%" >nul
if errorlevel 1 (
  echo Error: el reporte final RC debe arrancar en estado seguro: No aprobado.
  echo Archivo: %REPORT%
  exit /b 1
)

findstr /c:"No aprobado hasta completar smoke UX manual" "%UX_REPORT%" >nul
if errorlevel 1 (
  echo Error: el reporte UX debe conservar el bloqueo manual de aprobacion.
  echo Archivo: %UX_REPORT%
  exit /b 1
)

findstr /c:"No aprobado hasta completar smoke manual" "%RC_REPORT%" >nul
if errorlevel 1 (
  echo Error: el reporte instalable RC debe conservar el bloqueo manual de aprobacion.
  echo Archivo: %RC_REPORT%
  exit /b 1
)

findstr /i /c:"Aprobado automaticamente" "%REPORT%" "%RC_REPORT%" "%UX_REPORT%" >nul
if not errorlevel 1 (
  echo Error: ningun reporte manual debe decir que queda aprobado automaticamente.
  exit /b 1
)

findstr /c:"scripts\16-release-candidate.bat" "%GUIDE%" "%REPORT%" "%RELEASE_DOC%" >nul
if errorlevel 1 (
  echo Error: el smoke final debe apuntar al flujo RC vigente scripts\16-release-candidate.bat.
  exit /b 1
)

echo Documentos de smoke final RC verificados.
echo Guia: %GUIDE%
echo Reporte: %REPORT%
echo Smoke UX: %UX_REPORT%
endlocal
