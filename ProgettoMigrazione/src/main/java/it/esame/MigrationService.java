package it.esame;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MigrationService {

    private static final List<String> ORDINE_TABELLE = Arrays.asList("CLIENTI", "FATTURE", "UTENZE", "LETTURE");

    private static final Map<String, String> DJANGO_ENDPOINTS = new HashMap<>();
    static {
        DJANGO_ENDPOINTS.put("CLIENTI", "/clienti/");
        DJANGO_ENDPOINTS.put("FATTURE", "/fatture/");
        DJANGO_ENDPOINTS.put("UTENZE", "/utenze/");
        DJANGO_ENDPOINTS.put("LETTURE", "/letture/");
        DJANGO_ENDPOINTS.put("CONTEGGIO", "/conteggio/");
    }

    private static StatoMigrazione statoMigrazione = new StatoMigrazione();

    private final String phpDatiUrl;
    private final String phpConteggioUrl;
    private final String djangoBaseUrl;
    private final int batchSize;

    private final Gson gson = new Gson();
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private volatile String stato = "IN_ATTESA";
    private volatile String tabellaCorrente = "";
    private volatile int tupleMigrate = 0;
    private volatile String messaggioErrore = "";
    private final Set<String> tabelleCompletate = Collections.synchronizedSet(new LinkedHashSet<>());

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    public MigrationService() {
        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {
        }
        this.phpDatiUrl = props.getProperty("php.dati.url", "https://aquabear.altervista.org/Remote/APIDati.php");
        this.phpConteggioUrl = props.getProperty("php.conteggio.url", "https://aquabear.altervista.org/Remote/APIConteggio.php");
        this.djangoBaseUrl = props.getProperty("django.base.url", "http://localhost:8000/api");
        this.batchSize = Integer.parseInt(props.getProperty("batch.size", "400"));

        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size non valido");
        }
    }

    // DA RIVEDERE
    public synchronized int avviaMigrazione() {
        if ("IN_CORSO".equals(stato)) {
            return 409;
        }
        if (rawTabella == null || rawTabella.trim().isEmpty()) {
            this.stato = "ERRORE";
            this.messaggioErrore = "Nome tabella mancante.";
            return 400;
        }

        String tabella = rawTabella.trim().toUpperCase();
        int indice = ORDINE_TABELLE.indexOf(tabella);
        if (indice == -1) {
            this.stato = "ERRORE";
            this.messaggioErrore = "Tabella non valida: " + tabella;
            return 400;
        }

        if (indice > 0) {
            String precedente = ORDINE_TABELLE.get(indice - 1);
            if (!tabelleCompletate.contains(precedente)) {
                this.stato = "ERRORE";
                this.messaggioErrore = "Devi prima migrare la tabella " + precedente + "!";
                return 409;
            }
        }

        this.stato = "IN_CORSO";
        this.tabellaCorrente = tabella;
        this.tupleMigrate = 0;
        this.messaggioErrore = "";

        executor.submit(() -> eseguiCicloBatch(tabella));
        return 202;
    }

    // DA RIVEDERE
    private void eseguiCicloBatch(String tabella) {
        int offset = 0;
        try {
            while (true) {
                String phpJson = fetchFromPhp(tabella, offset, batchSize);
                int ricevute = countJsonObjects(phpJson);

                if (ricevute == 0) {
                    break;
                }

                boolean ok = sendToDjango(tabella, phpJson);
                if (!ok) {
                    this.stato = "ERRORE";
                    this.messaggioErrore = "Django ha rifiutato i dati di " + tabella + " all'offset " + offset;
                    return;
                }

                offset += ricevute;
                this.tupleMigrate = offset;

                if (ricevute < batchSize) {
                    break;
                }
            }

            this.tabelleCompletate.add(tabella);
            this.stato = "COMPLETATO";

        } catch (Exception e) {
            this.stato = "ERRORE";
            this.messaggioErrore = e.getMessage() != null ? e.getMessage() : "Errore sconosciuto";
        }
    }

    // DA ELIMINARE
    public String getStatoJson() {
        JsonObject obj = new JsonObject();
        obj.addProperty("stato", stato);
        obj.addProperty("tabellaCorrente", tabellaCorrente);
        obj.addProperty("tupleMigrate", tupleMigrate);
        obj.addProperty("errore", messaggioErrore);

        JsonArray arr = new JsonArray();
        synchronized (tabelleCompletate) {
            for (String t : tabelleCompletate) {
                arr.add(t);
            }
        }
        obj.add("tabelleCompletate", arr);
        return gson.toJson(obj);
    }

    // SPOSTATO
    private String fetchFromPhp(String tabella, int offset, int tuple) throws IOException {
        HttpUrl parsed = HttpUrl.parse(phpDatiUrl);
        if (parsed == null) {
            throw new IOException("URL PHP non valido: " + phpDatiUrl);
        }

        HttpUrl url = parsed.newBuilder()
                .addQueryParameter("tabella", tabella)
                .addQueryParameter("offset", String.valueOf(offset))
                .addQueryParameter("tuple", String.valueOf(tuple))
                .build();

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Altervista PHP ha risposto con errore HTTP: " + response.code());
            }
            return response.body().string();
        }
    }

    // SPOSTATO
    private boolean sendToDjango(String tabella, String jsonPayload) throws IOException {
        String url = djangoBaseUrl + DJANGO_ENDPOINTS.get(tabella);
        RequestBody body = RequestBody.create(jsonPayload, MediaType.get("application/json; charset=utf-8"));

        Request.Builder reqBuilder = new Request.Builder()
                .url(url)
                .post(body);

        try (Response response = client.newCall(reqBuilder.build()).execute()) {
            
            return response.isSuccessful();
        } //deve prendere numero righe presenti in django per passarlo a PHP
    }

    // DA ELIMINARE
    private int countJsonObjects(String json) throws IOException {
        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonArray()) {
            throw new IOException("PHP non ha restituito una lista JSON valida.");
        }
        return element.getAsJsonArray().size();
    }

    //FUNZIONI PER GESTIRE JSON HANDSHAKE
    //Prende da PHP json con dati su numero righe totali e lo ritorna come stringa
    // SPOSTATO
    private int[] prendiRigheTotali() throws IOException {
        HttpUrl url = HttpUrl.parse(phpConteggioUrl);
        if (url == null) {
            throw new IOException("URL PHP non valido: " + phpConteggioUrl);
        }

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Altervista PHP ha risposto con errore HTTP: " + response.code());
            }
            String risposta = response.body().string();
            int[] numeroRighe = new Gson().fromJson(risposta, int[].class);

            statoMigrazione.settaTotali(numeroRighe);
            
            return numeroRighe;
        }
    }

    //Prende da Django json con dati su numero righe caricate e lo ritorna come array
    // SPOSTATO
    private int[] prendiRigheCaricate() throws IOException {
        String url = djangoBaseUrl + DJANGO_ENDPOINTS.get("CONTEGGIO");

        Request.Builder reqBuilder = new Request.Builder()
                .url(url)
                .get();

        try (Response response = client.newCall(reqBuilder.build()).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Django ha risposto con errore: " + response.code());
            }
            JsonObject risposta = JsonParser.parseString(response.body().string()).getAsJsonObject();

            int[] numeroCaricate = new int[4];

            numeroCaricate[0] = risposta.get("righe_in_clienti").getAsInt();
            numeroCaricate[1] = risposta.get("righe_in_fatture").getAsInt();
            numeroCaricate[2] = risposta.get("righe_in_utenze").getAsInt();
            numeroCaricate[3] = risposta.get("righe_in_letture").getAsInt();
            return numeroCaricate;
        }
    }

    //Prende dai metodi precedenti le stringhe con valori, le mette insieme e le manda come json a interfaccia
    // DA ELIMINARE
    private JsonObject prendiDatiRighe() throws IOException {
        int[] righeCaricate = prendiRigheCaricate();
        int[] righeTotali = prendiRigheTotali();

        JsonObject json = new JsonObject();
        json.addProperty("clienti_caricati", righeCaricate[0]);
        json.addProperty("clienti_totali", righeTotali[0]);

        json.addProperty("fatture_caricate", righeCaricate[1]);
        json.addProperty("fatture_totali", righeTotali[1]);

        json.addProperty("utenze_caricate", righeCaricate[2]);
        json.addProperty("utenze_totali", righeTotali[2]);
        
        json.addProperty("letture_caricate", righeCaricate[3]);
        json.addProperty("letture_totali", righeTotali[3]);
        
        return json;
    }

    // DA TENERE
    public String gestioneGET(String url){
        switch(url) {
            case "/servlet?tipo=completo":
                return statoMigrazione.ritornaStato().toString();
            case "/servlet?tipo=leggero":
                return statoMigrazione.ritornaStatoLeggero(tabellaCorrente).toString();
            default:
                return null;
        }

    }


}