package ru.itmo.compiler.core.parser.ast;

public enum Type {
    NUMBER("number"),
    STRING("string"),
    BOOL("bool");

    private final String displayName;

    Type(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
