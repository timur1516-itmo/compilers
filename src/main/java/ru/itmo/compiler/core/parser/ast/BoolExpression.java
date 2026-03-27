package ru.itmo.compiler.core.parser.ast;

public class BoolExpression extends Expression {
    private final boolean value;

    public BoolExpression(boolean value) {
        this.value = value;
    }

    public boolean getValue() {
        return value;
    }
}
