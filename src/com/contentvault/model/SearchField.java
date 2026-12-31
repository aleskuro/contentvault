package com.contentvault.model;

/** One named piece of text in a record, so a result can say where it matched. */
public record SearchField(String name, String text) {
}
