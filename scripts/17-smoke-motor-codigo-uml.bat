@echo off
setlocal
cd /d "%~dp0.."

echo == Domain Model Studio :: smoke motor codigo a UML ==
echo Directorio: %CD%
echo.
echo Este smoke valida contratos del motor Java + TypeScript + Python.
echo No sustituye la suite completa ni los smoke manuales del release candidate.
echo.

echo [1/2] Verificar contrato estatico de release del motor
call scripts\internal\verify-sourcecode-release-contract.bat
if errorlevel 1 exit /b 1

echo.
echo [2/2] Ejecutar regresiones focales del motor
set DMS_SOURCECODE_SMOKE_TESTS=Tanda038GoldenSnapshotsTest,Tanda039FullStackJavaTypeScriptPythonRegressionTest,Tanda045PythonHttpCrossStackIntegrationTest,Tanda046CompatibilityParityCorpusRegressionTest,Tanda047MultiLanguageIncrementalCacheTest,Tanda048HistoricalRegressionClosureTest,Tanda049ReproducibilityManifestTest,Tanda050SourceCodeReleaseSmokeContractTest
call mvn -q -Dtest=%DMS_SOURCECODE_SMOKE_TESTS% test
if errorlevel 1 exit /b 1

echo.
echo Smoke focal del motor codigo a UML completado.
echo La aprobacion de RC sigue requiriendo suite completa y gates manuales.
endlocal
