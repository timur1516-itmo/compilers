package ru.itmo.compiler.core.interpreter;

import ru.itmo.compiler.core.parser.ast.Type;

import java.util.HashMap;
import java.util.Map;

public class RuntimeEnvironment {
    private final RuntimeEnvironment parent;
    private final Map<String, VariableSlot> variables = new HashMap<>();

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

    private VariableSlot resolve(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        if (parent != null) {
            return parent.resolve(name);
        }
        throw new RuntimeException("Variable '" + name + "' is not defined.");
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
}
