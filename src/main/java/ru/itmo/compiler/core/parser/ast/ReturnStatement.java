package ru.itmo.compiler.core.parser.ast;

public class ReturnStatement extends Statement {
    private final Expression value;

    public ReturnStatement(Expression value) {
        this.value = value;
    }

    public Expression getValue() {
        return value;
    }
}
