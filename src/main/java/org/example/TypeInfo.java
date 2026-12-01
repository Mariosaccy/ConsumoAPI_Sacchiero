package org.example;

// l'oggetto "type" dentro ogni elemento di "types", del JSON si tiene solo "name" (es. "grass") e si ignora "url"
public record TypeInfo(String name) {
}
