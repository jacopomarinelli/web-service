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

    // VARIABILI DELLA CLASSE
    private String tabellaCorrente;

    // COSTRUTTORE
    public Service() throws IOException{
        this.props = generaProperties();
        this.client = generaClient();

        this.urlPHP = props.getProperty("php.dati.url", "https://aquabear.altervista.org/Remote/APIDati.php");
        this.conteggioPHP = props.getProperty("php.conteggio.url", "https://aquabear.altervista.org/Remote/APIConteggio.php");
        this.urlDjango = props.getProperty("django.base.url", "http://localhost:8000/api");
        this.batchSize = Integer.parseInt(props.getProperty("batch.size", "500"));

        this.remoto = new ComRemota(urlPHP, conteggioPHP, client);
        this.locale = new ComLocale(urlDjango, DJANGO_ENDPOINTS, client);
        this.stato = new StatoMigrazione(remoto.restituisciTotali());
        this.executor = Executors.newSingleThreadExecutor();

    }

    // METODI MIGRATORI
    public void avviaMigrazione() {
    executor.submit(() -> {
        try {
            eseguiMigrazione();
        } catch (IOException e) {
            e.printStackTrace();
        }
    });
}

    public void eseguiMigrazione() throws IOException{
        for(String tabella : ORDINE_TABELLE) {
            this.tabellaCorrente = tabella;
            int offset = locale.tupleCaricate(tabella);
            if (offset < 0) {
            throw new IOException("Impossibile recuperare il numero di tuple: " + tabella);
            }
            stato.aggiornaStato(tabella, offset);
            migrazione(offset, tabella);
        }
    }

    public void migrazioneInterrotta(){
        try {
            for(String tabella : ORDINE_TABELLE) {
                if(stato.tabellaCaricati(tabella)!=stato.tabellaTotale(tabella) 
                    && stato.tabellaCaricati(tabella)!=-1) {
                migrazione(stato.tabellaCaricati(tabella), tabella);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void migrazione(int offset, String tabella){
        try {
            while (offset < stato.tabellaTotale(tabella)) { 
                String tuple = remoto.comunicazionePhp(tabella, offset, batchSize);
                boolean success = locale.comunicazioneDjango(tabella, tuple);
                if(success) {
                    offset = locale.tupleCaricate(tabella);
                    stato.aggiornaStato(tabella, offset);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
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
}
