package org.example;

import java.io.IOException;
import java.sql.SQLException;

// IO è una classe di Java 25+ con metodi statici per la console
// con l'import static si scrive println(...) e readln(...) invece di System.out.println e di uno Scanner
import static java.lang.IO.println;
import static java.lang.IO.readln;

public class Main {
    // da Java 25 il main può non essere public e non avere String[] args
    static void main() {
        Database db;
        try {
            // apre la connessione al file pokemonDB.sqlite (vedi costruttore di Database)
            db = Database.getIstanza();
        } catch (SQLException e) {
            // se il DB non si apre è inutile continuare, il programma finisce qui
            println("Impossibile aprire il database: " + e.getMessage());
            return;
        }

        API api = API.getIstanza();

        while (true) {
            // readln stampa il messaggio e aspetta che l'utente scriva una riga, restituisce null se l'input è finito (es. Ctrl+D)
            String input = readln("\nInserire nome o id del Pokemon (\"esci\" per uscire): ");

            if (input == null || input.trim().equalsIgnoreCase("esci")) {
                break;
            }
            // riga vuota o solo spazi: si richiede di nuovo senza fare chiamate
            if (input.isBlank()) {
                continue;
            }

            try {
                // 1) cerca prima nel DB locale, così non serve la rete se il Pokémon è già stato cercato
                Pokemon pokemon = db.cercaPokemon(input);

                if (pokemon != null) {
                    println("[trovato nel database]");
                } else {
                    // 2) non è nel DB: richiesta GET a PokéAPI, Gson trasforma il JSON nel record Pokemon
                    pokemon = api.getPokemonByName(input);

                    // 3) salva id, nome e tipi nelle tabelle, così la prossima ricerca entra nel ramo if sopra
                    db.salvaPokemon(pokemon);
                    println("[scaricato da PokeAPI e salvato nel database]");
                }

                // usa il toString scritto in Pokemon: #id nome | tipo 1 | tipo 2
                println(pokemon);

            } catch (IOException e) {
                // lanciata da getPokemonByName quando lo status non è 200 (es. 404 se il nome è sbagliato) o se manca la rete
                println("Pokemon non trovato o errore di rete: " + e.getMessage().replace("\n", " - "));
            } catch (InterruptedException e) {
                // lanciata da client.send se il thread viene interrotto mentre aspetta la risposta, si esce dal ciclo
                println("Richiesta interrotta");
                break;
            } catch (SQLException e) {
                // errore in una query di Database (lettura o salvataggio)
                println("Errore del database: " + e.getMessage());
            }
        }

        try {
            // chiude la connessione aperta all'inizio prima di terminare
            db.chiudi();
        } catch (SQLException e) {
            println("Errore nella chiusura del database: " + e.getMessage());
        }
        println("Programma terminato");
    }
}
