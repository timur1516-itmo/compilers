package ru.itmo.compiler.core.interpreter;

import ru.itmo.compiler.core.parser.ast.Type;
import ru.itmo.compiler.core.parser.ast.FunctionStatement;
import ru.itmo.compiler.core.parser.ast.Parameter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RuntimeEnvironment {
    private final RuntimeEnvironment parent;
    private final Map<String, VariableSlot> variables = new HashMap<>();
    private final Map<String, FunctionValue> functions = new HashMap<>();

    public RuntimeEnvironment() {
        this(null);
    }

    public RuntimeEnvironment(RuntimeEnvironment parent) {
        this.parent = parent;
    }

    public void define(String name, Type type, Object value) {
        if (variables.containsKey(name)) {
            throw new RuntimeException("Variable '" + name + "' is already defined in the current scope.");
        }
        variables.put(name, new VariableSlot(type, value));
    }

    public Object get(String name) {
        return resolve(name).getValue();
    }

    public Type getType(String name) {
        return resolve(name).getType();
    }

    public void assign(String name, Object value) {
        VariableSlot slot = resolve(name);
        slot.setValue(value);
    }

    public void defineFunction(FunctionStatement function) {
        if (functions.containsKey(function.getName())) {
            throw new RuntimeException("Function '" + function.getName() + "' is already defined in the current scope.");
        }
        functions.put(function.getName(), new FunctionValue(function, this));
    }

    public FunctionValue getFunction(String name) {
        return resolveFunction(name);
    }

    private VariableSlot resolve(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        if (parent != null) {
            return parent.resolve(name);
        }
        throw new RuntimeException("Variable '" + name + "' is not defined.");
    }

    private FunctionValue resolveFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }
        if (parent != null) {
            return parent.resolveFunction(name);
        }
        throw new RuntimeException("Function '" + name + "' is not defined.");
    }

    private static final class VariableSlot {
        private final Type type;
        private Object value;

        private VariableSlot(Type type, Object value) {
            this.type = type;
            this.value = value;
        }

        private Type getType() {
            return type;
        }

        private Object getValue() {
            return value;
        }

        private void setValue(Object value) {
            this.value = value;
        }
    }

    public static final class FunctionValue {
        private final FunctionStatement declaration;
        private final RuntimeEnvironment closure;

        private FunctionValue(FunctionStatement declaration, RuntimeEnvironment closure) {
            this.declaration = declaration;
            this.closure = closure;
        }

        public String getName() {
            return declaration.getName();
        }

        public List<Parameter> getParameters() {
            return declaration.getParameters();
        }

        public Type getReturnType() {
            return declaration.getReturnType();
        }

        public FunctionStatement getDeclaration() {
            return declaration;
        }

        public RuntimeEnvironment getClosure() {
            return closure;
        }
    }

    public static final class ArrayValue {
        private final Type elementType;
        private final Object[] elements;

        public ArrayValue(Type elementType, int size, Object defaultValue) {
            this.elementType = elementType;
            this.elements = new Object[size];
            for (int i = 0; i < size; i++) {
                elements[i] = defaultValue;
            }
        }

        public Type getElementType() {
            return elementType;
        }

        public int length() {
            return elements.length;
        }

        public Object get(int index) {
            return elements[index];
        }

        public void set(int index, Object value) {
            elements[index] = value;
        }
    }
}
