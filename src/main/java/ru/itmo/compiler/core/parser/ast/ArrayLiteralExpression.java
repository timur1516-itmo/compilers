package ru.itmo.compiler.core.parser.ast;

import java.util.List;

public class ArrayLiteralExpression extends Expression {
    private final List<Expression> elements;

    public ArrayLiteralExpression(List<Expression> elements) {
        this.elements = List.copyOf(elements);
    }

    public List<Expression> getElements() {
        return elements;
    }
}
