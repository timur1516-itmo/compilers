package ru.itmo.compiler.core.semantic;

import ru.itmo.compiler.core.parser.ast.Type;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SemanticEnvironment {

    private final SemanticEnvironment parent;
    private final Map<String, VariableInfo> variables = new HashMap<>();
    private final Map<String, FunctionInfo> functions = new HashMap<>();

    public SemanticEnvironment() {
        this(null);
    }

    public SemanticEnvironment(SemanticEnvironment parent) {
        this.parent = parent;
    }

    public boolean defineVariable(String name, Type type) {
        if (variables.containsKey(name)) {
            return false;
        }
        variables.put(name, new VariableInfo(type));
        return true;
    }

    public VariableInfo resolveVariable(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        return parent != null ? parent.resolveVariable(name) : null;
    }

    public void markVariableUsed(String name) {
        VariableInfo variableInfo = resolveVariable(name);
        if (variableInfo == null) {
            throw new RuntimeException("Variable " + name + " not defined");
        }
        variableInfo.markUsed();
    }

    public List<String> getUnusedVariablesInCurrentScope() {
        return variables.entrySet()
                .stream()
                .filter(e -> !e.getValue().isUsed())
                .map(Map.Entry::getKey)
                .sorted()
                .collect(Collectors.toList());
    }

    public boolean defineFunction(String name, List<Type> parameterTypes, Type returnType) {
        if (functions.containsKey(name)) {
            return false;
        }
        functions.put(name, new FunctionInfo(parameterTypes, returnType));
        return true;
    }

    public FunctionInfo resolveFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }
        return parent != null ? parent.resolveFunction(name) : null;
    }

    public static class VariableInfo {
        private final Type type;
        private boolean used;

        public VariableInfo(Type type) {
            this.type = type;
            this.used = false;
        }

        public Type getType() {
            return type;
        }

        public boolean isUsed() {
            return used;
        }

        public void markUsed() {
            used = true;
        }
    }

    public static class FunctionInfo {
        private final List<Type> parameterTypes;
        private final Type returnType;

        public FunctionInfo(List<Type> parameterTypes, Type returnType) {
            this.parameterTypes = List.copyOf(parameterTypes);
            this.returnType = returnType;
        }

        public List<Type> getParameterTypes() {
            return parameterTypes;
        }

        public Type getReturnType() {
            return returnType;
        }
    }
}
