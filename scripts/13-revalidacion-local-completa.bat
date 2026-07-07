@echo off
setlocal
cd /d "%~dp0.."

echo == Domain Model Studio :: revalidacion local completa ==
echo Directorio: %CD%
echo.
echo Este script ejecuta la parte automatizable de la revalidacion vigente.
echo Los smokes visuales siguen siendo manuales y quedan documentados en docs\testeo.
echo.

echo [1/7] Verificar entorno
call scripts\00-verificar-entorno.bat
if errorlevel 1 exit /b 1

echo.
echo [2/7] Ejecutar tests completos
call scripts\02-ejecutar-tests.bat
if errorlevel 1 exit /b 1

echo.
echo [3/7] Generar smoke render automatico
call scripts\internal\run-render-smoke.bat
if errorlevel 1 exit /b 1

echo.
echo [4/7] Recalcular metricas de refactor
call scripts\06-medir-refactor.bat
if errorlevel 1 exit /b 1

echo.
echo [5/7] Smoke focal motor codigo a UML
call scripts\17-smoke-motor-codigo-uml.bat
if errorlevel 1 exit /b 1

echo.
echo [6/7] Verificar documentos de smoke final RC
call scripts\internal\verify-final-smoke-docs.bat
if errorlevel 1 exit /b 1

echo.
echo [7/7] Verificar smoke UX visual post Tanda 014
call scripts\internal\verify-ux-regression-docs.bat
if errorlevel 1 exit /b 1

echo.
echo Revalidacion automatizable completada.
echo Completa manualmente, cuando aplique:
echo    docs\testeo\UI_SMOKE_MINIMO_EJECUTABLE.md
echo    docs\testeo\reportes\REPORTE_SMOKE_UI_MINIMO.md
echo    docs\tandas\REVALIDACION_LOCAL_COMPLETA_TANDA_37.md
echo    docs\testeo\reportes\REPORTE_REVALIDACION_LOCAL_COMPLETA.md
echo.
start "" "docs\testeo\reportes\REPORTE_REVALIDACION_LOCAL_COMPLETA.md"
endlocal
