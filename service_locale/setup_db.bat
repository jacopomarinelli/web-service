@echo off
REM Fa partire ogni percorso relativo dalla cartella dello script
cd /d "%~dp0"

REM -- Impostazioni modificabili --
set DB_NAME=migrazionedatiMarSal
set DB_USER=postgres
set DB_HOST=localhost

REM =============================================
REM    PREPARAZIONE DATABASE
REM =============================================

REM -- PostgreSQL --
REM Ricerca cartella PostgreSQL
set "PG_BIN="
for /f "delims=" %%d in ('dir /b /ad /o-n "C:\Program Files\PostgreSQL" 2^>nul') do (
    if not defined PG_BIN if exist "C:\Program Files\PostgreSQL\%%d\bin\psql.exe" set "PG_BIN=C:\Program Files\PostgreSQL\%%d\bin"
)
if not defined PG_BIN (
    echo     ERRORE: PostgreSQL non trovato in C:\Program Files\PostgreSQL.
    goto errore_installazione_postgres
)
set "PATH=%PG_BIN%;%PATH%"
psql --version >nul 2>&1
if errorlevel 1 (
    echo     ERRORE: PostgreSQL ^(psql^) non trovato nel PATH.
    goto errore_percorso_postgres
)

REM Verifica credenziali
set TENTATIVI=0
:chiedi_password
set /a TENTATIVI+=1
set /p PGPASSWORD=    Password PostgreSQL per l'utente %DB_USER%: 
psql -U %DB_USER% -h %DB_HOST% -d postgres -c "SELECT 1" >nul 2>&1
if errorlevel 1 (
    echo     Credenziali non valide o server PostgreSQL non raggiungibile.
    if %TENTATIVI% GEQ 3 goto errore
    goto chiedi_password
)
echo     Credenziali verificate.

REM Crea il database solo se non esiste gia
set DB_ESISTE=
for /f %%r in ('psql -U %DB_USER% -h %DB_HOST% -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='%DB_NAME%'"') do set DB_ESISTE=%%r
if "%DB_ESISTE%"=="1" (
    echo     Database gia presente.
) else (
    psql -U %DB_USER% -h %DB_HOST% -d postgres -c "CREATE DATABASE \"%DB_NAME%\"" >nul
    if errorlevel 1 (
        echo     ERRORE: creazione del database non riuscita.
        goto errore
    )
    echo     Database creato.
)
echo ---------------------------------------------

REM Ambiente virtuale e migrazioni Django
echo     Migrazioni Django in database...

if not exist "venv\Scripts\python.exe" (
    echo     Creazione ambiente virtuale...
    python -m venv venv
    if exist requirements.txt venv\Scripts\python.exe -m pip install -r requirements.txt
)

venv\Scripts\python.exe manage.py migrate
if errorlevel 1 (
    echo     ERRORE: migrazioni Django non riuscite.
    goto errore
)

echo     Tabelle create.
echo =============================================
echo    DATABASE PRONTO
echo =============================================
exit /b 0

:errore
echo.
echo =============================================
echo    PREPARAZIONE INTERROTTA
echo =============================================
pause
exit /b 1

:errore_installazione_postgres
echo.
echo =============================================
echo    ERRORE: POSTGRES NON TROVATO TRA I PROGRAMMI INSTALLATI
echo =============================================
pause
exit /b 1

:errore_percorso_postgres
echo.
echo =============================================
echo    ERRORE: POSTGRES NON TROVATO NEL PATH
echo =============================================
pause
exit /b 1

:errore_credenziali_postgres
echo.
echo =============================================
echo    ERRORE: CREDENZIALI POSTGRES NON VALIDE
echo =============================================
pause
exit /b 1