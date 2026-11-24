const TOTALI_TABELLE = {
    CLIENTI: 0,
    FATTURE: 0,
    UTENZE: 0,
    LETTURE: 0
};

async function aggiornamento(messaggio){

}

async function aggiornaTutto(messaggio){
    aggiornaDati(messaggio);
}

function aggiornaDati(handshake){
    TOTALI_TABELLE.CLIENTI = handshake.CLIENTI-TOTALI;
    TOTALI_TABELLE.FATTURE = handshake.FATTURE-TOTALI;
    TOTALI_TABELLE.UTENZE = handshake.UTENZE-TOTALI;
    TOTALI_TABELLE.LETTURE = handshake.LETTURE-TOTALI;
}

function aggiornaDati(messaggio, tabella) {
    let variable = tabella+"-TOTALI";
    TOTALI_TABELLE.tabella = messaggio.variable;
}

function aggiornaBarra(tabella, percentuale, classeStato) {
    const barra = document.getElementById("bar-" + tabella);
    const label = document.getElementById("pct-" + tabella);
    if (!barra || !label) return;

    barra.style.width = percentuale + "%";
    barra.classList.remove("in-corso", "completata");
    if (classeStato) {
        barra.classList.add(classeStato);
    }
}

function percentuale(numero, tabella){
    return (numero / TOTALI_TABELLE.tabella)*100
}