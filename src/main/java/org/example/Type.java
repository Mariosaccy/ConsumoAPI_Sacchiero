package org.example;

// un elemento dell'array "types" del JSON, es. { "slot": 1, "type": { "name": "grass", "url": "..." } }
// slot indica se è il tipo 1 o il tipo 2, type è l'oggetto annidato che contiene il nome
public record Type(int slot, TypeInfo type) {
}
