package ru.itmo.compiler.core.parser.ast;

import java.util.List;

public class FunctionStatement extends Statement {
    private final String name;
    private final List<Parameter> parameters;
    private final Type returnType;
    private final BlockStatement body;

    public FunctionStatement(String name, List<Parameter> parameters, Type returnType, BlockStatement body) {
        this.name = name;
        this.parameters = parameters;
        this.returnType = returnType;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public List<Parameter> getParameters() {
        return parameters;
    }

    public Type getReturnType() {
        return returnType;
    }

    public BlockStatement getBody() {
        return body;
    }
}
