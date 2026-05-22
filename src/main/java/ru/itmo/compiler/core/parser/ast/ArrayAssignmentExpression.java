package ru.itmo.compiler.core.parser.ast;

public class ArrayAssignmentExpression extends Expression {
    private final Expression array;
    private final Expression index;
    private final Expression value;

    public ArrayAssignmentExpression(Expression array, Expression index, Expression value) {
        this.array = array;
        this.index = index;
        this.value = value;
    }

    public Expression getArray() {
        return array;
    }

    public Expression getIndex() {
        return index;
    }

    public Expression getValue() {
        return value;
    }
}
