@echo off
setlocal
cd /d "%~dp0\..\.."

set MATRIX=src\test\resources\source-import-corpus\compatibility-parity-v1\MATRIX.md
set STATE=docs\sourcecode\ESTADO_MOTOR_CODIGO_UML.md
set GUIDE=docs\sourcecode\SMOKE_RELEASE_MOTOR_CODIGO_UML.md
set PY_WORKER=src\main\resources\sourcecode\python\dms-python-engine-v1.py
set SNAP_DIR=src\test\resources\source-import-corpus\golden-snapshots-v2\expected

echo == Domain Model Studio :: verificar contrato release motor codigo a UML ==
echo Directorio: %CD%
echo.

for %%F in (
  "%MATRIX%"
  "%STATE%"
  "%GUIDE%"
  "%PY_WORKER%"
  "%SNAP_DIR%\java-21-ast.backend.snap"
  "%SNAP_DIR%\java-21-ast.neutral.snap"
  "%SNAP_DIR%\typescript-lexical.backend.snap"
  "%SNAP_DIR%\typescript-lexical.neutral.snap"
  "%SNAP_DIR%\python-3.13-ast.backend.snap"
  "%SNAP_DIR%\python-3.13-ast.neutral.snap"
  "%SNAP_DIR%\fullstack-semantic.neutral.snap"
  "%SNAP_DIR%\fullstack-semantic.uml.snap"
) do (
  if not exist "%%~fF" (
    echo Error: falta evidencia versionada del motor:
    echo %%~fF
    exit /b 1
  )
)

findstr /c:"Java" "%STATE%" >nul
if errorlevel 1 exit /b 1
findstr /c:"TypeScript" "%STATE%" >nul
if errorlevel 1 exit /b 1
findstr /c:"Python" "%STATE%" >nul
if errorlevel 1 exit /b 1
findstr /c:"No aprobado automaticamente" "%GUIDE%" >nul
if errorlevel 1 (
  echo Error: la guia debe declarar que el smoke no autoaprueba el release.
  exit /b 1
)

echo Contrato estatico del motor verificado.
endlocal
