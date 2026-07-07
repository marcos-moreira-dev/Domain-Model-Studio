@echo off
setlocal
cd /d "%~dp0\..\.."

set UX_GUIDE=docs\tandas\SMOKE_UX_REGRESION_VISUAL_TANDA_014.md
set UX_REPORT=docs\tandas\REPORTE_SMOKE_UX_VISUAL_TANDA_014.md
set ALIGNMENT=docs\tandas\TANDA_014_SMOKE_REGRESION_VISUAL_UX.md

echo == Domain Model Studio :: verificar smoke UX visual ==
echo Directorio: %CD%
echo.

for %%F in ("%UX_GUIDE%" "%UX_REPORT%" "%ALIGNMENT%") do (
  if not exist "%%~fF" (
    echo Error: falta documento de smoke UX visual:
    echo %%~fF
    exit /b 1
  )
)

findstr /c:"No aprobado hasta completar smoke UX manual" "%UX_REPORT%" >nul
if errorlevel 1 (
  echo Error: el reporte UX debe arrancar en estado seguro: No aprobado.
  echo Archivo: %UX_REPORT%
  exit /b 1
)

findstr /i /c:"Aprobado automaticamente" "%UX_GUIDE%" "%UX_REPORT%" "%ALIGNMENT%" >nul
if not errorlevel 1 (
  echo Error: el smoke UX no puede declararse aprobado automaticamente.
  exit /b 1
)

for %%T in ("UML Secuencia" "Sidebars" "Exportar SVG" "Exportar PNG" "Guardar todo" "Cerrar todos") do (
  findstr /i /c:"%%~T" "%UX_GUIDE%" "%ALIGNMENT%" >nul
  if errorlevel 1 (
    echo Error: falta cobertura UX requerida: %%~T
    exit /b 1
  )
)

echo Documentos de smoke UX visual verificados.
echo Guia: %UX_GUIDE%
echo Reporte: %UX_REPORT%
endlocal
