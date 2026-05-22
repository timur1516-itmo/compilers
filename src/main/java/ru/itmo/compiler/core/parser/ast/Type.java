package ru.itmo.compiler.core.parser.ast;

import java.util.Objects;

public abstract class Type {
    public static final Type NUMBER = new PrimitiveType("number");
    public static final Type STRING = new PrimitiveType("string");
    public static final Type BOOL = new PrimitiveType("bool");

    public static Type arrayOf(Type elementType) {
        return new ArrayType(elementType);
    }

    public boolean isArray() {
        return false;
    }

    public Type getElementType() {
        throw new IllegalStateException("Type '" + this + "' is not an array.");
    }

    private static final class PrimitiveType extends Type {
        private final String displayName;

        private PrimitiveType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final class ArrayType extends Type {
        private final Type elementType;

        private ArrayType(Type elementType) {
            this.elementType = Objects.requireNonNull(elementType);
        }

        @Override
        public boolean isArray() {
            return true;
        }

        @Override
        public Type getElementType() {
            return elementType;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof ArrayType other)) {
                return false;
            }
            return elementType.equals(other.elementType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(elementType);
        }

        @Override
        public String toString() {
            return elementType + "[]";
        }
    }
}
