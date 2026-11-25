package it.esame;

import java.io.IOException;

import com.google.gson.Gson;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ComRemota {

    private final String phpDatiUrl;
    private final OkHttpClient client;
    private final String urlConteggio;

    public ComRemota(String url, String urlConteggio, OkHttpClient client){
        this.phpDatiUrl = url;
        this.client=client;
        this.urlConteggio=urlConteggio;
    }

    public String comunicazionePhp(String tabella, int offset, int tuple) throws IOException {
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

        // invio della richiesta
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Altervista PHP ha risposto con errore HTTP: " + response.code());
            }
            return response.body().string();
        }
    }

    public int[] restituisciTotali() throws IOException {
        HttpUrl url = HttpUrl.parse(urlConteggio);
        if (url == null) {
            throw new IOException("URL PHP non valido: " + urlConteggio);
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
            
            // SETTA TOTALI AGGIORNA I TOTALI DELLE TUPLE
            return numeroRighe;
        }
    }
    
}
