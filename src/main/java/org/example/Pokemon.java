package org.example;

import java.util.List;

// record = classe immutabile, Java genera da solo costruttore, getter (id(), name(), types()), equals e toString
// i nomi dei campi sono uguali alle chiavi del JSON di PokéAPI così Gson li riempie in automatico
public record Pokemon(int id, String name, List<Type> types) {

    // restituisce il nome del tipo con slot 1 (ogni Pokémon ce l'ha sempre)
    public String tipo1() {
        return tipoDelloSlot(1);
    }

    // restituisce il nome del tipo con slot 2, null se il Pokémon ha un solo tipo
    public String tipo2() {
        return tipoDelloSlot(2);
    }

    // scorre la lista types e cerca l'elemento con lo slot richiesto
    // non si usa types.get(0) / get(1) perché l'ordine della lista non è garantito, lo slot sì
    private String tipoDelloSlot(int slot) {
        for (Type t : types) {
            if (t.slot() == slot) {
                return t.type().name();
            }
        }
        return null;
    }

    // stampa id, nome e tipi su una riga, se tipo2 è null scrive "-"
    @Override
    public String toString() {
        return "#" + id + " " + name + " | tipo 1: " + tipo1() + " | tipo 2: " + (tipo2() != null ? tipo2() : "-");
    }
}
