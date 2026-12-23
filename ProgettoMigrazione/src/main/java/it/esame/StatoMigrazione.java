package it.esame;

import com.google.gson.JsonObject;

public class StatoMigrazione {

    // caricati
    private int clientiCaricati;
    private int fattureCaricate;
    private int utenzeCaricate;
    private int lettureCaricate;

    // totali
    private int clientiTotali;
    private int fattureTotali;
    private int utenzeTotali;
    private int lettureTotali;

    // completati?
    private boolean clientiCompletato;
    private boolean fattureCompletato;
    private boolean utenzeCompletato;
    private boolean lettureCompletato;

    // errore generico da mostrare all'utente (null = nessun errore)
    // volatile: scritto dal thread di migrazione, letto dal thread della servlet
    private volatile String errore = null;

    public StatoMigrazione(int[]totali){

        settaTotali(totali);
        
        this.clientiCaricati=0;
        this.clientiCompletato=false;
        
        this.fattureCaricate=0;
        this.fattureCompletato=false;
        
        this.utenzeCaricate=0;
        this.utenzeCompletato=false;

        this.lettureCaricate=0;
        this.lettureCompletato=false;

    }

    

    public String getErrore() {
        return errore;
    }

    public void setErrore(String errore) {
        this.errore = errore;
    }

    public void cancellaErrore() {
        this.errore = null;
    }

    public boolean isClientiCompletato() {
        return clientiCompletato;
    }

    public void setClientiCompletato(boolean clientiCompletato) {
        this.clientiCompletato = clientiCompletato;
    }

    public boolean isFattureCompletato() {
        return fattureCompletato;
    }

    public void setFattureCompletato(boolean fattureCompletato) {
        this.fattureCompletato = fattureCompletato;
    }

    public boolean isUtenzeCompletato() {
        return utenzeCompletato;
    }

    public void setUtenzeCompletato(boolean utenzeCompletato) {
        this.utenzeCompletato = utenzeCompletato;
    }

    public boolean isLettureCompletato() {
        return lettureCompletato;
    }

    public void setLettureCompletato(boolean lettureCompletato) {
        this.lettureCompletato = lettureCompletato;
    }

    public int getLettureTotali() {
        return lettureTotali;
    }

    public void setLettureTotali(int lettureTotali) {
        this.lettureTotali = lettureTotali;
    }

    public int getUtenzeTotali() {
        return utenzeTotali;
    }

    public void setUtenzeTotali(int utenzeTotali) {
        this.utenzeTotali = utenzeTotali;
    }

    public int getFattureTotali() {
        return fattureTotali;
    }

    public void setFattureTotali(int fattureTotali) {
        this.fattureTotali = fattureTotali;
    }

    public int getClientiTotali() {
        return clientiTotali;
    }

    public void setClientiTotali(int clientiTotali) {
        this.clientiTotali = clientiTotali;
    }

    public int getLettureCaricate() {
        return lettureCaricate;
    }

    public void setLettureCaricate(int lettureCaricate) {
        this.lettureCaricate = lettureCaricate;
    }

    public int getUtenzeCaricate() {
        return utenzeCaricate;
    }

    public void setUtenzeCaricate(int utenzeCaricate) {
        this.utenzeCaricate = utenzeCaricate;
    }

    public int getFattureCaricate() {
        return fattureCaricate;
    }

    public void setFattureCaricate(int fattureCaricate) {
        this.fattureCaricate = fattureCaricate;
    }

    public int getClientiCaricati() {
        return clientiCaricati;
    }

    public void setClientiCaricati(int clientiCaricati) {
        this.clientiCaricati = clientiCaricati;
    }

    public JsonObject ritornaStato() { //json complesso con campi annidati
        JsonObject json = new JsonObject();
        json.addProperty("tipo", "completo");

        json.addProperty("CLIENTI-CARICATI", clientiCaricati);
        json.addProperty("CLIENTI-TOTALI", clientiTotali);

        json.addProperty("FATTURE-CARICATE", fattureCaricate);
        json.addProperty("FATTURE-TOTALI", fattureTotali);

        json.addProperty("UTENZE-CARICATE", utenzeCaricate);
        json.addProperty("UTENZE-TOTALI", utenzeTotali);
        
        json.addProperty("LETTURE-CARICATE", lettureCaricate);
        json.addProperty("LETTURE-TOTALI", lettureTotali);

        json.addProperty("errore", errore);
        
        return json;
    }

    public JsonObject ritornaStatoLeggero(String tabella){
        String valore = tabella.toUpperCase();

        JsonObject json = new JsonObject();
        json.addProperty("tipo", "leggero");
        json.addProperty("tabella", valore);
        json.addProperty("errore", errore);
        switch(valore){
            case "CLIENTI":
                json.addProperty("tuple", clientiCaricati);
                break;
            case "LETTURE":
                json.addProperty("tuple", lettureCaricate);
                break;
            case "UTENZE":
                json.addProperty("tuple", utenzeCaricate);
                break;
            case "FATTURE":
                json.addProperty("tuple", fattureCaricate);
                break;
            default:
                json.addProperty("tuple", -1);
                break;
        }
        return json;
    }

    private void settaTotali(int[] valori) {
        clientiTotali = valori[0];
        fattureTotali = valori[1];
        utenzeTotali = valori[2];
        lettureTotali = valori[3];
    }

    public void aggiornaStato(String tabella, int offset){
        switch(tabella){
            case "CLIENTI": clientiCaricati = offset;
            break;
            case "LETTURE": lettureCaricate = offset;
            break;
            case "UTENZE": utenzeCaricate = offset;
            break;
            case "FATTURE": fattureCaricate = offset;
            break;
        }
    }

    public int tabellaCaricati(String tabella) {
        switch(tabella){
            case "CLIENTI": return clientiCaricati;
            case "LETTURE": return lettureCaricate;
            case "UTENZE": return utenzeCaricate;
            case "FATTURE": return fattureCaricate;
            default: return -1;
        }
    }

    public int tabellaTotale(String tabella){
        switch(tabella){
            case "CLIENTI": return clientiTotali;
            case "LETTURE": return lettureTotali;
            case "UTENZE": return utenzeTotali;
            case "FATTURE": return fattureTotali;
            default: return -1;
        }
    }


}
