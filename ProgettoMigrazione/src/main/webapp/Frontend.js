/**update sistema versione 9.7*/
const URL_SERVLET = "migrate";
const INTERVALLO_POLLING = 1000; // ms
const INTERVALLO_RIPROVA = 3000; // ms, tentativi di connessione alla servlet all'avvio
const ERRORE_SERVLET = "Servlet fuori servizio";
const TABELLE = ["CLIENTI", "FATTURE", "UTENZE", "LETTURE"]; // ordine di migrazione

const TOTALI_TABELLE = { CLIENTI: 0, FATTURE: 0, UTENZE: 0, LETTURE: 0 };
const COMPLETI_TABELLE = { CLIENTI: 0, FATTURE: 0, UTENZE: 0, LETTURE: 0 };

const PROBLEMI = [
    "Il componente Django sul tuo computer ha smesso di funzionare correttamente.", /**P0 */
    "Il componente Java sul tuo computer ha smesso di funzionare correttamente.", /**P1 */
    "La relativa scheda di comando è stata chiusa.", /**P2 */
    "Un processo di sistema si è chiuso bruscamente.", /**P3 */
    "La connessione con Altervista è caduta.", /**P4 */
    "I server Altervista sono temporaneamente fuori uso.", /**P5 */
    "Si è verificato un problema generico.",/**P6 */
    "Potresti aver aperto il programma senza connessione ad internet." /**7 */
];

const SOLUZIONI = [
    "Controlla e ristabilisci la tua connessione a Internet.",
    "Riavvia l'applicazione manualmente, il refresh della pagina non funzionerà.",
    "Riprova più tardi."
];

let bottone = null;
let timerPolling = null;

/** COMUNICAZIONE SERVLET */

async function richiediJSON(tipo) {

    console.log("========== RICHIESTA ALLA SERVLET ==========");
    console.log("Tipo richiesto:", tipo);

    const risposta = await fetch(URL_SERVLET + "?tipo=" + tipo);

    console.log("HTTP Status:", risposta.status);

    if (!risposta.ok) {
        throw new Error("Errore HTTP " + risposta.status);
    }

    const dati = await risposta.json();

    console.log("JSON RICEVUTO:", dati);

    console.log("JSON FORMATTATO:");
    console.log(JSON.stringify(dati, null, 4));

    console.log("============================================");

    return dati;
}
/**async function richiediJSON(tipo) {
    const risposta = await fetch(URL_SERVLET + "?tipo=" + tipo);
    if (!risposta.ok) throw new Error("Errore HTTP " + risposta.status);
    return risposta.json();
}*/

function recuperaJH() {
    return richiediJSON("completo");
}

function recuperaJHleggero() {
    return richiediJSON("leggero");
}

async function avvia() {
    disabilitaBottone();
    nascondiErrore();
    let risposta;
    try {
        risposta = await fetch(URL_SERVLET, {
            method: "POST",
            headers: { "Content-Type": "text/plain" },
            body: "AVVIA"
        });
    } catch (errore) {
        // fetch fallisce solo se la servlet non e raggiungibile
        console.error("Avvio fallito:", errore);
        gestisciErrore(ERRORE_SERVLET);
        abilitaBottone();
        return;
    }

    console.log("HTTP STATUS:", risposta.status);
    let risultato = null;
    try {
        risultato = await risposta.json();
    } catch (errore) {
        console.error("Risposta di avvio non in formato JSON:", errore);
    }
    console.log("RISPOSTA AVVIO SERVLET:", risultato);

    if (!risposta.ok || !risultato || risultato.ok !== true) {
        gestisciErrore((risultato && risultato.messaggio) || ERRORE_SERVLET);
        abilitaBottone(); // la migrazione non è partita, si può riprovare
        return;
    }

    avviaPolling();
}

/** STATO INTERNO */

// Riceve il JH completo e riallinea tutto lo stato
/*function aggiornaDati(handshake) {
    console.log("HANDSHAKE RICEVUTO:", handshake);

    for (const t of TABELLE) {
        TOTALI_TABELLE[t] = handshake[t + "-TOTALI"];
        COMPLETI_TABELLE[t] = handshake[t + "-COMPLETI"];
    }

    console.log(t, {
            totale: TOTALI_TABELLE[t],
            completo: COMPLETI_TABELLE[t]
        });

    aggiornaInterfaccia();
}*/

function aggiornaDati(handshake) {
    console.log("HANDSHAKE RICEVUTO:", handshake);

    for (const t of TABELLE) {
        TOTALI_TABELLE[t] = handshake[t + "-TOTALI"];
        COMPLETI_TABELLE[t] = handshake[t + "-CARICATI"] ?? handshake[t + "-CARICATE"] ?? 0;
        console.log(t, { totale: TOTALI_TABELLE[t], completo: COMPLETI_TABELLE[t] });
    }

    aggiornaInterfaccia();
}

// Riceve il JH leggero: { tipo, tabella, tuple }
function applicaLeggero(leggero) {
    const indice = TABELLE.indexOf(leggero.tabella);
    if (indice === -1) return;
    // le tabelle precedenti a quella in corso sono già complete
    for (let i = 0; i < indice; i++) {
        COMPLETI_TABELLE[TABELLE[i]] = TOTALI_TABELLE[TABELLE[i]];
    }
    COMPLETI_TABELLE[leggero.tabella] = leggero.tuple;
    aggiornaInterfaccia();
}

function calcolaCaricate() {
    return TABELLE.reduce((somma, t) => somma + COMPLETI_TABELLE[t], 0);
}

function calcolaTotali() {
    return TABELLE.reduce((somma, t) => somma + TOTALI_TABELLE[t], 0);
}

function analisiStato() {
    const caricate = calcolaCaricate();
    const totali = calcolaTotali();

    if (totali > 0 && caricate === totali) return 300; // terminata
    if (caricate === 0) return 100;                    // non ancora partita
    return 200;                                        // in corso
}

/** INTERFACCIA */

function percentuale(numero, tabella) {
    const totale = TOTALI_TABELLE[tabella];

    console.log("Calcolo percentuale:", {
        tabella,
        numero,
        totale
    });

    if (!totale) return 0;
    const valore = (numero / totale) * 100;
    return Math.round(Math.max(0, Math.min(100, valore)));
}

function aggiornaBarra(tabella, perc) {
    const barra = document.getElementById("barra-" + tabella);
    const label = document.getElementById("percentuale-" + tabella);
    if (!barra || !label) return;

    barra.style.width = perc + "%";
    label.textContent = perc + "%";
    barra.classList.toggle("completata", perc === 100);
    barra.classList.toggle("in-corso", perc > 0 && perc < 100);
}

function aggiornaInterfaccia() {
    for (const t of TABELLE) {
        aggiornaBarra(t, percentuale(COMPLETI_TABELLE[t], t));
    }
}

function abilitaBottone() {
    if (bottone) bottone.disabled = false;
}

function disabilitaBottone() {
    if (bottone) bottone.disabled = true;
}

// Il pulsante è abilitato SOLO se la migrazione non è partita
function decisione(risultato) {
    if (risultato === 100) abilitaBottone();
    else disabilitaBottone();
}

/** POLLING*/

function avviaPolling() {
    fermaPolling();
    ciclo();
}

function fermaPolling() {
    if (timerPolling) clearTimeout(timerPolling);
    timerPolling = null;
}

async function ciclo() {
    let dati = null; // ultima risposta valida della servlet (null = servlet non raggiungibile)
    try {
        dati = await recuperaJHleggero();
        applicaLeggero(dati);
    } catch (errore) {
        // stato possibilmente inconsistente: si torna al JH completo (caso 2)
        try {
            dati = await recuperaJH();
            aggiornaDati(dati);
        } catch (errore2) {
            console.error("Servlet non raggiungibile:", errore2);
            dati = null;
            gestisciErrore(ERRORE_SERVLET); // si continua a riprovare: se torna su, l'errore sparisce
        }
    }

    if (dati && dati.errore) {
        // la servlet ha fermato la migrazione: niente nuovo giro, l'utente può riprovare
        gestisciErrore(dati.errore);
        abilitaBottone();
        return;
    }
    if (dati) nascondiErrore();

    if (analisiStato() === 300) {
        decisione(300);
        console.log("Migrazione completata");
        return; // niente nuovo giro
    }
    timerPolling = setTimeout(ciclo, INTERVALLO_POLLING);
}

/** AVVIO PAGINA */

async function inizializza() {
    bottone = document.getElementById("bottone-avvia");
    if (bottone) bottone.addEventListener("click", avvia);
    disabilitaBottone(); // bloccato finché non si conosce lo stato
    await caricaStatoIniziale();
}

async function caricaStatoIniziale() {
    let dati;
    try {
        dati = await recuperaJH();
    } catch (errore) {
        console.error("Impossibile recuperare lo stato iniziale:", errore);
        gestisciErrore(ERRORE_SERVLET);
        timerPolling = setTimeout(caricaStatoIniziale, INTERVALLO_RIPROVA); // riprova finché la servlet non risponde
        return;
    }
    aggiornaDati(dati);

    if (dati.errore) {
        // pagina ricaricata dopo una migrazione fermata da un errore
        gestisciErrore(dati.errore);
        abilitaBottone();
        return;
    }
    nascondiErrore();

    const stato = analisiStato();
    decisione(stato);
    if (stato === 200) avviaPolling(); // pagina ricaricata a migrazione in corso
}
/**ERRORI */


function mostraErrore(errore, problemi, soluzioni) {
    const elementoErrore = document.getElementById("box-errore");
    const elementoTitolo = document.getElementById("titolo-errore");
    const elementoProblema = document.getElementById("problemi-errore");
    const elementoSoluzione = document.getElementById("consigli-errore");

    if (elementoErrore && elementoTitolo && elementoProblema && elementoSoluzione) {

        elementoTitolo.textContent = errore;

        elementoProblema.innerHTML = "";
        problemi.forEach(problema => {
            const elemento = document.createElement("p");
            elemento.textContent = "• " + problema;
            elementoProblema.appendChild(elemento);
        });

        elementoSoluzione.innerHTML = "";
        soluzioni.forEach(soluzione => {
            const elemento = document.createElement("p");
            elemento.textContent = "• " + soluzione;
            elementoSoluzione.appendChild(elemento);
        });

        elementoErrore.hidden = false;
    }
}



function nascondiErrore() {
    const elementoErrore = document.getElementById("box-errore");
    const elementoTitolo = document.getElementById("titolo-errore");
    const elementoProblema = document.getElementById("problemi-errore");
    const elementoSoluzione = document.getElementById("consigli-errore");
    if (elementoErrore) {
        elementoErrore.hidden = true;
    }
    if (elementoTitolo) elementoTitolo.textContent = "";
    if (elementoProblema) elementoProblema.innerHTML = "";
    if (elementoSoluzione) elementoSoluzione.innerHTML = "";
}



function gestisciErrore(codiceErrore) {

    let problemi = [];
    let soluzioni = [];

    switch (codiceErrore) {

        case ERRORE_SERVLET:
            problemi = [PROBLEMI[1], PROBLEMI[2], PROBLEMI[3], PROBLEMI[7]];
            soluzioni = [SOLUZIONI[0], SOLUZIONI[1]];
            break;

        case "Errore nella comunicazione con il server locale":
            problemi = [PROBLEMI[0], PROBLEMI[2], PROBLEMI[3]];
            soluzioni = [SOLUZIONI[1]];
            break;

        case "Errore di connessione con il server remoto":
            problemi = [PROBLEMI[4], PROBLEMI[5]];
            soluzioni = [SOLUZIONI[0], SOLUZIONI[2]];
            break;

        case "Impossibile avviare la migrazione":
            problemi = [PROBLEMI[0], PROBLEMI[1], PROBLEMI[2], PROBLEMI[3]];
            soluzioni = [SOLUZIONI[1]];
            break;

        default:
            problemi = [PROBLEMI[6]];
            soluzioni = [SOLUZIONI[0], SOLUZIONI[1]];
            break;
    }

    mostraErrore(codiceErrore, problemi, soluzioni);
}


window.addEventListener("DOMContentLoaded", inizializza);