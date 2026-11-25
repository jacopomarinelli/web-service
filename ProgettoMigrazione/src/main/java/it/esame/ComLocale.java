package it.esame;

import java.io.IOException;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ComLocale {

    private final String djangoBaseUrl;
    private final Map<String, String> DJANGO_ENDPOINTS;
    private final OkHttpClient client;

    public ComLocale(String url, Map<String, String> DJANGO_ENDPOINTS, OkHttpClient client){
        this.djangoBaseUrl = url;
        this.DJANGO_ENDPOINTS = DJANGO_ENDPOINTS;
        this.client = client;
    }

    public  boolean comunicazioneDjango(String tabella, String dati) throws IOException {
        String url = djangoBaseUrl + DJANGO_ENDPOINTS.get(tabella);
        RequestBody body = RequestBody.create(dati, MediaType.get("application/json; charset=utf-8"));

        Request.Builder reqBuilder = new Request.Builder()
                .url(url)
                .post(body);

        try (Response response = client.newCall(reqBuilder.build()).execute()) {
            
            return response.isSuccessful();
        }
    }

    public  int[] restituisciCaricate() throws IOException {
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

    public int tupleCaricate(String tabella) {
    int valore = -1;
    try {
        int[] caricate = restituisciCaricate();
        switch(tabella) {
            case "CLIENTI":
                valore = caricate[0];
                break;
            case "FATTURE":
                valore = caricate[1];
                break;
            case "UTENZE":
                valore = caricate[2];
                break;
            case "LETTURE":
                valore = caricate[3];
                break;
            default:
                valore = -1;
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
    return valore;
}
    
}
