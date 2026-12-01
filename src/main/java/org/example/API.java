package org.example;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class API {
    // unica istanza della classe (singleton), null finché nessuno chiama getIstanza()
    private static API istanza = null;

    // client HTTP creato una volta sola e riusato per tutte le richieste
    private final HttpClient client;
    private final String baseURL = "https://pokeapi.co/api/v2/";

    private API() { // costruttore privato: nessuno può fare new API()
        this.client = HttpClient.newHttpClient();
    }

    // crea l'istanza solo alla prima chiamata, poi restituisce sempre la stessa
    public static API getIstanza() {
        if(istanza == null){
            istanza = new API();
        }
        return istanza;
    }

    // l'endpoint pokemon/{x} di PokéAPI accetta sia il nome che l'id, quindi basta un solo metodo
    public Pokemon getPokemonByName(String name) throws IOException, InterruptedException {
        // PokéAPI vuole i nomi in minuscolo, trim toglie gli spazi messi per sbaglio all'inizio e alla fine
        // URLEncoder sostituisce i caratteri non validi in un URL (es. spazio -> +) così URI.create non lancia eccezioni
        String nomeOId = URLEncoder.encode(name.trim().toLowerCase(), StandardCharsets.UTF_8);

        // richiesta GET verso es. https://pokeapi.co/api/v2/pokemon/pikachu
        HttpRequest httpRequest =
                HttpRequest.newBuilder()
                        .GET()
                        .uri(URI.create(baseURL + "pokemon/" + nomeOId))
                        .build();

        // send è bloccante: aspetta la risposta e BodyHandlers.ofString() mette il corpo (il JSON) in una String
        HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        // 200 = ok, se il Pokémon non esiste PokéAPI risponde 404
        if (response.statusCode() != 200) {
            throw new IOException("Error: "+ response.statusCode() + "\nFailed to retrieve pokemon data");
        }

        Gson gson = new Gson();

        // Gson riempie il record Pokemon prendendo dal JSON solo i campi con lo stesso nome (id, name, types)
        // tutti gli altri campi del JSON (abilità, statistiche, sprite...) vengono ignorati
        return gson.fromJson(response.body(), Pokemon.class);
    }
}
