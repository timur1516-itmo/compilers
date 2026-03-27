package ru.itmo.compiler.core.parser.ast;

public class AssignExpression extends Expression {
    private final String name;
    private final Expression value;

    public AssignExpression(String name, Expression value) {
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public Expression getValue() {
        return value;
    }
}
