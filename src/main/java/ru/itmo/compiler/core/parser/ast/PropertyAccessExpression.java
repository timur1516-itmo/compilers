package ru.itmo.compiler.core.parser.ast;

public class PropertyAccessExpression extends Expression {
    private final Expression target;
    private final String propertyName;

    public PropertyAccessExpression(Expression target, String propertyName) {
        this.target = target;
        this.propertyName = propertyName;
    }

    public Expression getTarget() {
        return target;
    }

    public String getPropertyName() {
        return propertyName;
    }
}
