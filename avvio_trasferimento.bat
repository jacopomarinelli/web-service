@echo off
REM Fa partire ogni percorso relativo dalla cartella dello script
cd /d "%~dp0service_locale"

REM -- Impostazioni modificabili --
REM DB_NAME, DB_USER, DB_HOST e la password (PGPASSWORD) vengono impostati da setup_db.bat
REM nella stessa sessione, e Django li eredita quando viene avviato piu sotto.
set WAR_TOMCAT9=..\ProgettoMigrazione\WAR\migrazione-tomcat9.war
set WAR_TOMCAT11=..\ProgettoMigrazione\WAR\migrazione-tomcat11.war

echo =============================================
echo    AVVIO SERVIZIO MIGRAZIONE DATI
echo =============================================

echo     Verifica prerequisiti...

REM Controlla Python, poi Tomcat con la sua versione, poi un Java adatto a quel Tomcat.
call trova_percorsi.bat nopause
if errorlevel 1 goto errore

echo     Tomcat versione %TOMCAT_MAJOR% rilevata.
echo     Prerequisiti soddisfatti.
echo ---------------------------------------------

REM Preparazione del database (crea db, ambiente virtuale e tabelle, e chiede la password)
echo     Preparazione database...

call setup_db.bat nopause
if errorlevel 1 (
    echo     ERRORE: preparazione del database non riuscita.
    goto errore
)

REM Dopo il setup l'ambiente virtuale deve esistere
if not exist "venv\Scripts\python.exe" (
    echo     ERRORE: ambiente virtuale non trovato dopo il setup.
    goto errore
)
echo ---------------------------------------------

REM Avvio Django (in una finestra separata, con l'interprete del venv creato da setup_db.bat)
echo     Avvio Django...

start "Django" /min venv\Scripts\python.exe manage.py runserver 8000 --noreload

REM Attende che Django risponda
set ATTESO=0
:attendi_django
timeout /t 1 /nobreak >nul
curl -s -o nul http://127.0.0.1:8000/ && goto django_pronto
set /a ATTESO+=1
if %ATTESO% LSS 30 goto attendi_django
echo     ERRORE: Django non risponde su http://localhost:8000
goto errore
:django_pronto
echo     Django avviato su http://localhost:8000
echo ---------------------------------------------

REM Installazione Servlet (WAR scelto in base alla versione di Tomcat)
echo     Installazione Servlet...

if %TOMCAT_MAJOR% GEQ 11 (
    set WAR_SCELTO=%WAR_TOMCAT11%
) else (
    set WAR_SCELTO=%WAR_TOMCAT9%
)
if not exist "%WAR_SCELTO%" (
    echo     ERRORE: file "%WAR_SCELTO%" non trovato.
    goto errore
)
copy /y "%WAR_SCELTO%" "%CATALINA_HOME%\webapps\migrazione.war" >nul
if errorlevel 1 (
    echo     ERRORE: copia del WAR non riuscita ^(permessi su webapps?^).
    goto errore
)
echo     Servlet installata.

REM Avvio Tomcat
echo     Avvio Tomcat...

call "%CATALINA_HOME%\bin\startup.bat"

REM Attende che la webapp risponda
set ATTESO=0
:attendi_tomcat
timeout /t 1 /nobreak >nul
curl -s -o nul http://127.0.0.1:8080/migrazione/ && goto tomcat_pronto
set /a ATTESO+=1
if %ATTESO% LSS 60 goto attendi_tomcat
echo     ERRORE: Tomcat non risponde su http://localhost:8080/migrazione/
goto errore
:tomcat_pronto
echo     Tomcat avviato su http://localhost:8080
echo ---------------------------------------------

REM Apertura browser
echo     Apertura browser...
start "" "http://localhost:8080/migrazione/"

echo =============================================
echo    AVVIO COMPLETATO
echo =============================================
echo     Non chiudere le schede aperte fino alla
echo     fine della migrazione dei dati.
pause
exit /b 0

:errore
echo.
echo =============================================
echo    AVVIO INTERROTTO
echo =============================================
pause
exit /b 1