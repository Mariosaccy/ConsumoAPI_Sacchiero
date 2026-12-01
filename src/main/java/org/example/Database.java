package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class Database {
    // unica istanza della classe (singleton), come in API
    private static Database istanza = null;

    // "jdbc:sqlite:" dice a DriverManager di usare il driver sqlite-jdbc aggiunto nel pom
    // il percorso è relativo alla cartella da cui parte il programma, cioè la cartella del progetto
    private static final String URL = "jdbc:sqlite:pokemonDB.sqlite";

    // connessione aperta una volta sola e riusata per tutte le query
    private final Connection connessione;

    private Database() throws SQLException { // costruttore privato: nessuno può fare new Database()
        connessione = DriverManager.getConnection(URL);

        // in SQLite i vincoli "references" (chiavi esterne) sono ignorati se non si attivano a ogni connessione
        try (Statement st = connessione.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
    }

    // crea l'istanza (e quindi apre la connessione) solo alla prima chiamata
    public static Database getIstanza() throws SQLException {
        if (istanza == null) {
            istanza = new Database();
        }
        return istanza;
    }

    // cerca il Pokémon nel DB per id (se l'input è un numero) o per nome, restituisce null se non c'è
    public Pokemon cercaPokemon(String nomeOId) throws SQLException {
        // stessa pulizia fatta in API.getPokemonByName, così "Pikachu " e "pikachu" trovano la stessa riga
        String input = nomeOId.trim().toLowerCase();

        // matches("\\d+") è vero se la stringa è fatta solo di cifre, quindi l'utente ha scritto un id
        boolean isId = input.matches("\\d+");

        // JOIN tra le tre tabelle: da Pokemon si passa a PokemonType (tabella ponte) e da lì a Type per avere il nome del tipo
        // esce una riga per ogni tipo del Pokémon (1 o 2 righe), ordinate per slot
        String sql = "SELECT p.Id, p.Nome, t.Nome AS NomeTipo, pt.Slot " +
                     "FROM Pokemon p " +
                     "JOIN PokemonType pt ON pt.PokemonId = p.Id " +
                     "JOIN Type t ON t.Id = pt.TypeId " +
                     "WHERE " + (isId ? "p.Id = ?" : "p.Nome = ?") + " " +
                     "ORDER BY pt.Slot";

        // PreparedStatement con il ? al posto del valore: il driver inserisce il dato in modo sicuro (niente SQL injection)
        // try-with-resources chiude da solo statement e ResultSet alla fine del blocco
        try (PreparedStatement ps = connessione.prepareStatement(sql)) {
            if (isId) {
                ps.setInt(1, Integer.parseInt(input));
            } else {
                ps.setString(1, input);
            }

            try (ResultSet rs = ps.executeQuery()) {
                int id = 0;
                String nome = null;
                List<Type> tipi = new ArrayList<>();

                // rs.next() passa alla riga successiva e restituisce false quando le righe sono finite
                while (rs.next()) {
                    // id e nome sono uguali in tutte le righe, si sovrascrivono ogni volta senza problemi
                    id = rs.getInt("Id");
                    nome = rs.getString("Nome");

                    // ricostruisce gli stessi record che crea Gson dal JSON, così il Pokemon del DB è identico a quello dell'API
                    tipi.add(new Type(rs.getInt("Slot"), new TypeInfo(rs.getString("NomeTipo"))));
                }

                // nome è ancora null solo se il while non è mai entrato, cioè la query non ha trovato righe
                if (nome == null) {
                    return null;
                }
                return new Pokemon(id, nome, tipi);
            }
        }
    }

    // salva il Pokémon nelle tabelle Pokemon, Type e PokemonType
    public void salvaPokemon(Pokemon pokemon) throws SQLException {
        // con autocommit disattivato le insert non diventano definitive finché non si chiama commit()
        // così se una insert fallisce si annulla tutto e non resta un Pokémon salvato a metà (senza tipi)
        connessione.setAutoCommit(false);
        try {
            try (PreparedStatement ps = connessione.prepareStatement(
                    "INSERT INTO Pokemon (Id, Nome) VALUES (?, ?)")) {
                ps.setInt(1, pokemon.id());
                ps.setString(2, pokemon.name());
                ps.executeUpdate();
            }

            // una riga in PokemonType per ogni tipo, collegando l'id del Pokémon all'id del tipo
            try (PreparedStatement ps = connessione.prepareStatement(
                    "INSERT INTO PokemonType (PokemonId, TypeId, Slot) VALUES (?, ?, ?)")) {
                for (Type t : pokemon.types()) {
                    ps.setInt(1, pokemon.id());
                    ps.setInt(2, getIdTipo(t.type().name()));
                    ps.setInt(3, t.slot());
                    ps.executeUpdate();
                }
            }

            connessione.commit();
        } catch (SQLException e) {
            // annulla tutte le insert fatte dopo setAutoCommit(false) e rilancia l'errore a chi ha chiamato
            connessione.rollback();
            throw e;
        } finally {
            // rimette la connessione come prima, eseguito sia se va tutto bene sia in caso di errore
            connessione.setAutoCommit(true);
        }
    }

    // restituisce l'Id del tipo nella tabella Type, inserendolo prima se non c'è ancora
    private int getIdTipo(String nomeTipo) throws SQLException {
        // prima cerca se il tipo (es. grass) è già stato salvato da un altro Pokémon
        try (PreparedStatement ps = connessione.prepareStatement(
                "SELECT Id FROM Type WHERE Nome = ?")) {
            ps.setString(1, nomeTipo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("Id");
                }
            }
        }

        // se non c'è lo inserisce, l'Id non si passa perché lo genera l'autoincrement
        // RETURN_GENERATED_KEYS chiede al driver di tenere da parte l'Id appena creato
        try (PreparedStatement ps = connessione.prepareStatement(
                "INSERT INTO Type (Nome) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nomeTipo);
            ps.executeUpdate();

            // getGeneratedKeys restituisce un ResultSet con una sola riga e una sola colonna: l'Id generato
            try (ResultSet chiavi = ps.getGeneratedKeys()) {
                chiavi.next();
                return chiavi.getInt(1);
            }
        }
    }

    // chiude la connessione al file del DB, da chiamare quando il programma termina
    public void chiudi() throws SQLException {
        connessione.close();
    }
}
