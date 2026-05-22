package ru.itmo.compiler.core.parser.ast;

public class ArrayCreationExpression extends Expression {
    private final Type elementType;
    private final Expression size;

    public ArrayCreationExpression(Type elementType, Expression size) {
        this.elementType = elementType;
        this.size = size;
    }

    public Type getElementType() {
        return elementType;
    }

    public Expression getSize() {
        return size;
    }
}
