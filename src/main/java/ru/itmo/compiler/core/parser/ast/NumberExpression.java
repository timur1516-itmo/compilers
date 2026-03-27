package ru.itmo.compiler.core.parser.ast;

public class NumberExpression extends Expression {
    private final double value;

    public NumberExpression(double value) {
        this.value = value;
    }

    public double getValue() {
        return value;
    }
}
