@echo off
echo ============================================================
echo    CERCA PERCORSI DI PYTHON, TOMCAT E JAVA
echo ============================================================

set "TP_PAUSA=1"
if /i "%~1"=="nopause" set "TP_PAUSA="

echo     Ricerca di Python, Tomcat e Java...

call :python
if errorlevel 1 goto fallito
call :tomcat
if errorlevel 1 goto fallito
call :java
if errorlevel 1 goto fallito

call :pulisci
exit /b 0

:fallito
if defined TP_PAUSA pause
call :pulisci
exit /b 1

echo ============================================================
echo    PYTHON
echo ============================================================
REM Verifica se risponde al comando "python"
:python
python --version >nul 2>&1
if not errorlevel 1 goto python_ok

REM Se non risponde cerca l'installazione
REM - cerca con il launcher "py"
set "TP_PY="
where py >nul 2>&1
if not errorlevel 1 for /f "delims=" %%p in ('py -3 -c "import sys,os;print(os.path.dirname(sys.executable))" 2^>nul') do set "TP_PY=%%p"
if defined TP_PY if exist "%TP_PY%\python.exe" goto python_trovato

REM - cerca in cartelle di installazione abituali
set "TP_PY="
for /d %%d in ("%LocalAppData%\Programs\Python\Python3*" "%ProgramFiles%\Python3*" "C:\Python3*") do if exist "%%~d\python.exe" set "TP_PY=%%~d"
if defined TP_PY goto python_trovato

REM Se non trovato in casi precedenti, si considera non installato
goto python_non_installato

:python_trovato
set "PATH=%TP_PY%;%PATH%"
echo    Python aggiunto al PATH
python --version >nul 2>&1
if errorlevel 1 goto python_non_utilizzabile

:python_ok
for /f "delims=" %%v in ('python --version 2^>^&1') do echo     %%v
exit /b 0

:python_non_installato
call :banner_errore "PYTHON NON INSTALLATO" "Installare Python (la consegna indica la versione 3.12)."
exit /b 1

:python_non_utilizzabile
call :banner_errore "PYTHON TROVATO MA NON UTILIZZABILE" "Il comando python non parte nemmeno dopo l'aggiunta al PATH: verificare l'installazione."
exit /b 1

echo ============================================================
echo    TOMCAT
echo ============================================================

REM Verifica se CATALINA_HOME è valida
:tomcat
if not defined CATALINA_HOME goto tomcat_cerca
if exist "%CATALINA_HOME%\bin\startup.bat" goto tomcat_ok
echo     Attenzione: CATALINA_HOME non valida: "%CATALINA_HOME%". Viene ignorata.
set "CATALINA_HOME="

REM Se CATALINA_HOME non definita, cerca Tomcat nelle cartelle di installazione abituali
:tomcat_cerca
set "TP_T="
for /d %%d in ("%ProgramFiles%\Apache Software Foundation\Tomcat*" "%ProgramFiles%\apache-tomcat*" "C:\tomcat*" "C:\apache-tomcat*" "%UserProfile%\apache-tomcat*" "%UserProfile%\Downloads\apache-tomcat*" "%UserProfile%\Desktop\apache-tomcat*") do if exist "%%~d\bin\startup.bat" set "TP_T=%%~d"
if defined TP_T goto tomcat_trovato
if errorlevel 1 goto tomcat_non_installato

REM Aggiunge CATALINA_HOME come variabile se trovato Tomcat
:tomcat_trovato
set "CATALINA_HOME=%TP_T%"
echo     CATALINA_HOME impostata

:tomcat_ok
if not exist "%CATALINA_HOME%\lib\catalina.jar" goto tomcat_incompleto
call :tomcat_versione
if errorlevel 1 goto tomcat_versione_illeggibile
echo     Tomcat pronto: CATALINA_HOME=%CATALINA_HOME%
echo     Versione di Tomcat: %TOMCAT_FULL%
exit /b 0

:tomcat_non_installato
call :banner_errore "TOMCAT NON INSTALLATO" "Installare Tomcat (versione 9 oppure 11) e, se serve, impostare CATALINA_HOME."
exit /b 1

:tomcat_incompleto
call :banner_errore "TOMCAT INCOMPLETO" "Manca lib\catalina.jar in CATALINA_HOME: la cartella non e un'installazione di Tomcat."
exit /b 1

:tomcat_versione_illeggibile
call :banner_errore "VERSIONE DI TOMCAT NON LEGGIBILE" "Impossibile leggerla da RELEASE-NOTES e da lib\catalina.jar."
exit /b 1

REM Legge la versione di Tomcat, imposta TOMCAT_FULL (es. 9.0.89) e TOMCAT_MAJOR (es. 9)
:tomcat_versione
set "TOMCAT_FULL="
set "TOMCAT_MAJOR="

REM Legge riga "Apache Tomcat Version" in file RELEASE-NOTES
if exist "%CATALINA_HOME%\RELEASE-NOTES" for /f "tokens=4" %%v in ('findstr /C:"Apache Tomcat Version" "%CATALINA_HOME%\RELEASE-NOTES"') do if not defined TOMCAT_FULL set "TOMCAT_FULL=%%v"

REM Legge ServerInfo.properties dentro catalina.jar (tar incluso in Windows 10 e 11)
if not defined TOMCAT_FULL for /f "tokens=2 delims==" %%v in ('tar -xOf "%CATALINA_HOME%\lib\catalina.jar" org/apache/catalina/util/ServerInfo.properties 2^>nul ^| findstr /C:"server.number"') do if not defined TOMCAT_FULL set "TOMCAT_FULL=%%v"

REM Se Java gia funziona, lo chiede a Tomcat stesso
if not defined TOMCAT_FULL java -version >nul 2>&1 && for /f "tokens=2 delims=:" %%a in ('java -cp "%CATALINA_HOME%\lib\catalina.jar" org.apache.catalina.util.ServerInfo ^| findstr /C:"Server number"') do set "TOMCAT_FULL=%%a"

if not defined TOMCAT_FULL exit /b 1
for /f "tokens=*" %%t in ("%TOMCAT_FULL%") do set "TOMCAT_FULL=%%t"
for /f "tokens=1 delims=. " %%m in ("%TOMCAT_FULL%") do set "TOMCAT_MAJOR=%%m"
if not defined TOMCAT_MAJOR exit /b 1
echo %TOMCAT_MAJOR%| findstr /R "^[0-9][0-9]*$" >nul
if errorlevel 1 exit /b 1
exit /b 0

echo ============================================================
echo    JAVA
echo ============================================================
REM  Serve una versione adatta al Tomcat trovato (TOMCAT_MAJOR).
REM  Tomcat (startup.bat) richiede inoltre JAVA_HOME o JRE_HOME.
REM  Ordine di ricerca, si ferma al primo Java adatto:
REM    1) JAVA_HOME
REM    2) il comando java nel PATH (ricava JAVA_HOME da Java stesso)
REM    3) le cartelle di installazione abituali (sceglie la versione piu alta)
REM    4) il percorso indicato dall'utente
REM  Errori distinti: non installato / troppo vecchio / non utilizzabile.
REM ============================================================
:java
set "TP_JMIN=8"
if %TOMCAT_MAJOR% GEQ 11 set "TP_JMIN=17"
set "TP_J="
set "TP_JBEST=0"
set "TP_JVISTO=0"
set "TP_JESISTE="

REM Verifica JAVA_HOME
if not defined JAVA_HOME goto java_path
if exist "%JAVA_HOME%\bin\java.exe" goto java_1_valuta
echo     Attenzione: JAVA_HOME non valida: "%JAVA_HOME%"
set "JAVA_HOME="
goto java_path
:java_1_valuta
call :java_valuta "%JAVA_HOME%"
if defined TP_J goto java_scelto
echo     JAVA_HOME non adatta a Tomcat %TOMCAT_MAJOR% ^(serve Java %TP_JMIN% o successivo^)

:java_path
REM Cerca java nel PATH
java -version >nul 2>&1
if errorlevel 1 goto java_cartelle
call :java_info java
if not defined TP_JH goto java_cartelle
call :java_valuta "%TP_JH%"
if defined TP_J goto java_scelto

:java_cartelle
REM Cerca nelle cartelle di installazione abituali
for /d %%d in ("%ProgramFiles%\Java\*" "%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Amazon Corretto\*" "%ProgramFiles%\Zulu\*" "%ProgramFiles%\BellSoft\*") do if exist "%%~d\bin\java.exe" call :java_valuta "%%~d"
if defined TP_J goto java_scelto

:java_fallito
if not "%TP_JVISTO%"=="0" goto java_troppo_vecchio
if defined TP_JESISTE goto java_non_utilizzabile
goto java_non_installato

:java_scelto
if /i "%JAVA_HOME%"=="%TP_J%" goto java_home_gia_ok
set "JAVA_HOME=%TP_J%"
echo     JAVA_HOME impostata per questa sessione: "%JAVA_HOME%".
:java_home_gia_ok
REM mette il Java scelto davanti a eventuali altri Java nel PATH
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo     Java pronto: versione %TP_JBEST%, JAVA_HOME=%JAVA_HOME%
exit /b 0

:java_non_installato
call :banner_errore "JAVA NON INSTALLATO" "Installare Java %TP_JMIN% o successivo (richiesto da Tomcat %TOMCAT_MAJOR%)."
exit /b 1

:java_troppo_vecchio
call :banner_errore "JAVA TROPPO VECCHIO PER TOMCAT %TOMCAT_MAJOR%" "Trovato al massimo Java %TP_JVISTO%, ma serve Java %TP_JMIN% o successivo."
exit /b 1

:java_non_utilizzabile
call :banner_errore "JAVA TROVATO MA NON UTILIZZABILE" "Il file java.exe esiste ma non parte: verificare l'installazione."
exit /b 1

REM Interroga un java.exe: imposta TP_JH (cartella java.home) e TP_JMAJ (versione principale).
REM %1 = percorso di java.exe tra virgolette, oppure java per quello nel PATH.
REM Se Java non parte le variabili restano vuote ed esce con 1.
:java_info
set "TP_JH="
set "TP_JV="
set "TP_JMAJ="
for /f "tokens=1,* delims== " %%a in ('"%~1" -XshowSettings:properties -version 2^>^&1') do (
    if "%%a"=="java.home" set "TP_JH=%%b"
    if "%%a"=="java.specification.version" set "TP_JV=%%b"
)
if not defined TP_JV exit /b 1
REM Java 8 dichiara "1.8": si prende il numero dopo "1."
if "%TP_JV:~0,2%"=="1." set "TP_JV=%TP_JV:~2%"
for /f "tokens=1 delims=." %%m in ("%TP_JV%") do set "TP_JMAJ=%%m"
if not defined TP_JMAJ exit /b 1
exit /b 0

REM Valuta una cartella JAVA_HOME candidata (%1).
REM Se versione sufficiente e piu alta di quella gia scelta, la mette in TP_J.
REM Tiene traccia della versione piu alta vista (TP_JVISTO) e se esiste almeno un java.exe (TP_JESISTE).
:java_valuta
if not exist "%~1\bin\java.exe" exit /b 0
set "TP_JESISTE=1"
call :java_info "%~1\bin\java.exe"
if not defined TP_JMAJ exit /b 0
if %TP_JMAJ% GTR %TP_JVISTO% set "TP_JVISTO=%TP_JMAJ%"
if %TP_JMAJ% LSS %TP_JMIN% exit /b 0
if %TP_JMAJ% LSS %TP_JBEST% exit /b 0
set "TP_J=%~1"
set "TP_JBEST=%TP_JMAJ%"
exit /b 0


REM  FUNZIONI DI SERVIZIO

REM Stampa un riquadro di errore. %1 = titolo, %2 = dettaglio (facoltativo)
:banner_errore
echo.
echo =============================================
echo    ERRORE: %~1
echo =============================================
if not "%~2"=="" echo     %~2
exit /b 0

REM Cancella le variabili di lavoro (TOMCAT_FULL e TOMCAT_MAJOR restano a chi chiama)
:pulisci
set "TP_PAUSA="
set "TP_PY="
set "TP_T="
set "TP_R="
set "TP_J="
set "TP_JC="
set "TP_JH="
set "TP_JV="
set "TP_JMAJ="
set "TP_JMIN="
set "TP_JBEST="
set "TP_JVISTO="
set "TP_JESISTE="
exit /b 0