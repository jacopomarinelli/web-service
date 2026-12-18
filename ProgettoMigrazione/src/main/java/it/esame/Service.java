package it.esame;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.google.gson.JsonObject;

import okhttp3.OkHttpClient;

public class Service {

    // STATO DELLA MIGRAZIONE
    private StatoMigrazione stato;

    //THREAD
    private final ExecutorService executor;

    // CONNESSIONE
    private ComRemota remoto;
    private ComLocale locale;
    private OkHttpClient client;

    // CONFIGURAZIONE
    private Properties props;
    private final String urlPHP;
    private final String conteggioPHP;
    private final String urlDjango;
    private final int batchSize;

    // TABELLE ORDINATE
    private static final List<String> ORDINE_TABELLE = Arrays.asList("CLIENTI", "FATTURE", "UTENZE", "LETTURE");
    private static final Map<String, String> DJANGO_ENDPOINTS = new HashMap<>();
    static {
        DJANGO_ENDPOINTS.put("CLIENTI", "/clienti/");
        DJANGO_ENDPOINTS.put("FATTURE", "/fatture/");
        DJANGO_ENDPOINTS.put("UTENZE", "/utenze/");
        DJANGO_ENDPOINTS.put("LETTURE", "/letture/");
        DJANGO_ENDPOINTS.put("CONTEGGIO", "/conteggi/");
    }

    // MESSAGGI DI ERRORE GENERICI (mostrati all'utente dal frontend)
    public static final String ERRORE_LOCALE = "Errore nella comunicazione con il server locale";
    public static final String ERRORE_REMOTO = "Errore di connessione con il server remoto";
    public static final String ERRORE_SERVLET = "Servlet fuori servizio";

    // VARIABILI DELLA CLASSE
    private String tabellaCorrente = ORDINE_TABELLE.get(0);

    // COSTRUTTORE
    public Service() throws IOException{
        this.props = generaProperties();
        this.client = generaClient();

        this.urlPHP = props.getProperty("php.dati.url", "http://aquabear.altervista.org/Remote/APIDati.php");
        this.conteggioPHP = props.getProperty("php.conteggio.url", "http://aquabear.altervista.org/Remote/APIConteggio.php");
        this.urlDjango = props.getProperty("django.base.url", "http://localhost:8000/api");
        this.batchSize = Integer.parseInt(props.getProperty("batch.size", "500"));

        this.remoto = new ComRemota(urlPHP, conteggioPHP, client);
        this.locale = new ComLocale(urlDjango, DJANGO_ENDPOINTS, client);
        this.stato = new StatoMigrazione(remoto.restituisciTotali());
        this.executor = Executors.newSingleThreadExecutor();

    }

    // METODI MIGRATORI
    public void avviaMigrazione() {
        // l'errore precedente va cancellato subito (prima della risposta alla POST),
        // altrimenti il primo polling del frontend leggerebbe ancora il vecchio errore
        stato.cancellaErrore();
        executor.submit(() -> {
            try {
                eseguiMigrazione();
            } catch (Exception e) {
                // qualsiasi imprevisto nel thread di migrazione non deve restare silenzioso
                segnalaErrore(ERRORE_SERVLET, e);
            }
        });
    }

    public void eseguiMigrazione() {
        for(String tabella : ORDINE_TABELLE) {
            this.tabellaCorrente = tabella;
            int offset = locale.tupleCaricate(tabella);
            if (offset < 0) {
                // Django non raggiungibile (o risposta non valida): impossibile proseguire
                segnalaErrore(ERRORE_LOCALE, null);
                return;
            }
            stato.aggiornaStato(tabella, offset);
            if (!migrazione(offset, tabella)) {
                return; // errore già segnalato: si ferma tutta la migrazione
            }
        }
    }

    // ritorna true se la tabella è stata migrata, false se si è verificato un errore bloccante
    private boolean migrazione(int offset, String tabella){
        while (offset < stato.tabellaTotale(tabella)) {
            String tuple;
            try {
                tuple = remoto.comunicazionePhp(tabella, offset, batchSize);
            } catch (IOException e) {
                segnalaErrore(ERRORE_REMOTO, e);
                return false;
            }

            boolean success;
            try {
                success = locale.comunicazioneDjango(tabella, tuple);
            } catch (IOException e) {
                segnalaErrore(ERRORE_LOCALE, e);
                return false;
            }
            if (!success) {
                // Django ha risposto con errore: senza questo controllo il ciclo
                // ripeterebbe all'infinito la stessa richiesta
                segnalaErrore(ERRORE_LOCALE, null);
                return false;
            }

            int caricate = locale.tupleCaricate(tabella);
            if (caricate < 0) {
                segnalaErrore(ERRORE_LOCALE, null);
                return false;
            }
            offset = caricate;
            stato.aggiornaStato(tabella, offset);
        }
        return true;
    }

    // Salva il messaggio generico nello stato (finisce nel JSON) e logga il dettaglio tecnico
    private void segnalaErrore(String messaggio, Exception causa) {
        stato.setErrore(messaggio);
        System.err.println("[Migrazione] " + messaggio + " (tabella: " + tabellaCorrente + ")");
        if (causa != null) {
            causa.printStackTrace();
        }
    }

    // METODI DI SERVIZIO
    private Properties generaProperties() {
        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new RuntimeException("File config.properties non trovato");
            }
            props.load(is);
            return props;
        } catch (IOException e) {
            throw new RuntimeException("Errore nella lettura delle proprietà", e);
        }
    }

    private OkHttpClient generaClient() {
        OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();
        return client;
    }

    //METODI GESTIONE RICHIESTE
    public String gestioneGET(String tipo){
        switch(tipo) {
            case "completo":
                return stato.ritornaStato().toString();
            case "leggero":
                return stato.ritornaStatoLeggero(tabellaCorrente).toString();
            default:
                return null;
        }

    }

    public String ritornaConferma(String messaggio, boolean valore){
        JsonObject json = new JsonObject();
            json.addProperty("ok", valore);
            json.addProperty("messaggio", messaggio);
        return json.toString();
    }
}
