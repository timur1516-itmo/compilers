package ru.itmo.compiler.core.parser.ast;

import java.util.List;

public class CallExpression extends Expression {
    private final String functionName;
    private final List<Expression> arguments;

    public CallExpression(String functionName, List<Expression> arguments) {
        this.functionName = functionName;
        this.arguments = arguments;
    }

    public String getFunctionName() {
        return functionName;
    }

    public List<Expression> getArguments() {
        return arguments;
    }
}
