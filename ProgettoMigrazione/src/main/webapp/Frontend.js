/**update sistema versione 7*/
const URL_SERVLET = "migrate";
const INTERVALLO_POLLING = 1000; // ms
const TABELLE = ["CLIENTI", "FATTURE", "UTENZE", "LETTURE"]; // ordine di migrazione

const TOTALI_TABELLE = { CLIENTI: 0, FATTURE: 0, UTENZE: 0, LETTURE: 0 };
const COMPLETI_TABELLE = { CLIENTI: 0, FATTURE: 0, UTENZE: 0, LETTURE: 0 };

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
    try {
        const risposta = await fetch(URL_SERVLET, {
            method: "POST",
            headers: { "Content-Type": "text/plain" },
            body: "AVVIA"
        });

        console.log("HTTP STATUS:", risposta.status);
        const risultato = await risposta.json();

        console.log("RISPOSTA AVVIO SERVLET:", risultato);

        if (!risposta.ok || risultato.ok !== true) throw new Error(risultato.messaggio || "La servlet non ha confermato l'avvio");

        avviaPolling();
    } catch (errore) {

        console.error("Avvio fallito:", errore);
        mostraErrore("Avvio migrazione fallito: " + errore.message);
        abilitaBottone(); // la migrazione non è partita, si può riprovare
    }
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
    try {
        applicaLeggero(await recuperaJHleggero());
    } catch (errore) {
        // stato possibilmente inconsistente: si torna al JH completo (caso 2)
        try {
            aggiornaDati(await recuperaJH());
        } catch (errore2) {
            console.error("Servlet non raggiungibile:", errore2);
        }
    }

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

    try {
        aggiornaDati(await recuperaJH());
    } catch (errore) {
        console.error("Impossibile recuperare lo stato iniziale:", errore);
        return;
    }

    const stato = analisiStato();
    decisione(stato);
    if (stato === 200) avviaPolling(); // pagina ricaricata a migrazione in corso
}
/**ERRORI */

function mostraErrore(messaggio) {
    const elemento = document.getElementById("errore-migrazione");

    if (elemento) {
        elemento.textContent = messaggio;
        elemento.style.display = "block";
    }
}

function nascondiErrore() {
    const elemento = document.getElementById("errore-migrazione");

    if (elemento) {
        elemento.textContent = "";
        elemento.style.display = "none";
    }
}

window.addEventListener("DOMContentLoaded", inizializza);