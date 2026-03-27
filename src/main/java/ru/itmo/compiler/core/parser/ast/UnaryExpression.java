package ru.itmo.compiler.core.parser.ast;

import ru.itmo.compiler.core.lexer.TokenType;

public class UnaryExpression extends Expression {
    private final TokenType operator;
    private final Expression right;

    public UnaryExpression(TokenType operator, Expression right) {
        this.operator = operator;
        this.right = right;
    }

    public TokenType getOperator() {
        return operator;
    }

    public Expression getRight() {
        return right;
    }
}
