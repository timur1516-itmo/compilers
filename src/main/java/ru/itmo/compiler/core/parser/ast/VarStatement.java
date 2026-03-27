package ru.itmo.compiler.core.parser.ast;

public class VarStatement extends Statement {
    private final String name;
    private final Type type;
    private final Expression initializer;

    public VarStatement(String name, Type type, Expression initializer) {
        this.name = name;
        this.type = type;
        this.initializer = initializer;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public Expression getInitializer() {
        return initializer;
    }
}
