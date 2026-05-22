package ru.itmo.compiler.core.interpreter;

import ru.itmo.compiler.core.lexer.TokenType;
import ru.itmo.compiler.core.parser.ast.*;

import java.io.PrintStream;
import java.util.List;
import java.util.Objects;

public class TreeInterpreter {
    private RuntimeEnvironment environment = new RuntimeEnvironment();
    private final PrintStream output;

    public TreeInterpreter(PrintStream output) {
        this.output = output;
    }

    public void interpret(List<Statement> statements) {
        for (Statement statement : statements) {
            execute(statement);
        }
    }

    public Object evaluate(Expression expression) {
        if (expression instanceof NumberExpression numberExpression) {
            return numberExpression.getValue();
        }
        if (expression instanceof StringExpression stringExpression) {
            return stringExpression.getValue();
        }
        if (expression instanceof BoolExpression boolExpression) {
            return boolExpression.getValue();
        }
        if (expression instanceof VariableExpression variableExpression) {
            return environment.get(variableExpression.getName());
        }
        if (expression instanceof AssignExpression assignExpression) {
            Object value = evaluate(assignExpression.getValue());
            Type expectedType = environment.getType(assignExpression.getName());
            requireType(value, expectedType, "Cannot assign value to variable '" + assignExpression.getName() + "'.");
            environment.assign(assignExpression.getName(), value);
            return value;
        }
        if (expression instanceof ArrayAssignmentExpression arrayAssignmentExpression) {
            RuntimeEnvironment.ArrayValue arrayValue = asArray(evaluate(arrayAssignmentExpression.getArray()));
            int index = asArrayIndex(evaluate(arrayAssignmentExpression.getIndex()), "Array index must be an integer.");
            checkBounds(arrayValue, index);
            Object value = evaluate(arrayAssignmentExpression.getValue());
            requireType(value, arrayValue.getElementType(), "Cannot assign value to array element.");
            arrayValue.set(index, value);
            return value;
        }
        if (expression instanceof UnaryExpression unaryExpression) {
            return evaluateUnary(unaryExpression);
        }
        if (expression instanceof CallExpression callExpression) {
            return evaluateCall(callExpression);
        }
        if (expression instanceof ArrayLiteralExpression arrayLiteralExpression) {
            return evaluateArrayLiteral(arrayLiteralExpression);
        }
        if (expression instanceof ArrayCreationExpression arrayCreationExpression) {
            return evaluateArrayCreation(arrayCreationExpression);
        }
        if (expression instanceof ArrayAccessExpression arrayAccessExpression) {
            RuntimeEnvironment.ArrayValue arrayValue = asArray(evaluate(arrayAccessExpression.getArray()));
            int index = asArrayIndex(evaluate(arrayAccessExpression.getIndex()), "Array index must be an integer.");
            checkBounds(arrayValue, index);
            return arrayValue.get(index);
        }
        if (expression instanceof PropertyAccessExpression propertyAccessExpression) {
            return evaluatePropertyAccess(propertyAccessExpression);
        }
        if (expression instanceof BinaryExpression binaryExpression) {
            return evaluateBinary(binaryExpression);
        }

        throw new RuntimeException("Unsupported expression type: " + expression.getClass().getSimpleName());
    }

    public void execute(Statement statement) {
        if (statement instanceof VarStatement varStatement) {
            Object value = evaluate(varStatement.getInitializer());
            requireType(value, varStatement.getType(),
                    "Cannot assign initializer to variable '" + varStatement.getName() + "'.");
            environment.define(varStatement.getName(), varStatement.getType(), value);
            return;
        }
        if (statement instanceof FunctionStatement functionStatement) {
            environment.defineFunction(functionStatement);
            return;
        }
        if (statement instanceof PrintStatement printStatement) {
            output.println(formatValue(evaluate(printStatement.getExpression())));
            return;
        }
        if (statement instanceof ExpressionStatement expressionStatement) {
            evaluate(expressionStatement.getExpression());
            return;
        }
        if (statement instanceof ReturnStatement returnStatement) {
            Object value = evaluate(returnStatement.getValue());
            throw new ReturnSignal(value);
        }
        if (statement instanceof BlockStatement blockStatement) {
            executeBlock(blockStatement.getStatements(), new RuntimeEnvironment(environment));
            return;
        }
        if (statement instanceof IfStatement ifStatement) {
            if (asBoolean(evaluate(ifStatement.getCondition()))) {
                execute(ifStatement.getThenBranch());
            } else if (ifStatement.getElseBranch() != null) {
                execute(ifStatement.getElseBranch());
            }
            return;
        }
        if (statement instanceof WhileStatement whileStatement) {
            while (asBoolean(evaluate(whileStatement.getCondition()))) {
                execute(whileStatement.getBody());
            }
            return;
        }

        throw new RuntimeException("Unsupported statement type: " + statement.getClass().getSimpleName());
    }

    private void executeBlock(List<Statement> statements, RuntimeEnvironment scopedEnvironment) {
        RuntimeEnvironment previous = environment;
        try {
            environment = scopedEnvironment;
            for (Statement statement : statements) {
                execute(statement);
            }
        } finally {
            environment = previous;
        }
    }

    private Object evaluateUnary(UnaryExpression expression) {
        Object operand = evaluate(expression.getRight());
        return switch (expression.getOperator()) {
            case MINUS -> -asNumber(operand);
            case EXCL -> !asBoolean(operand);
            default -> throw new RuntimeException("Unsupported unary operator: " + expression.getOperator());
        };
    }

    private Object evaluateCall(CallExpression expression) {
        RuntimeEnvironment.FunctionValue function = environment.getFunction(expression.getFunctionName());

        if (function.getParameters().size() != expression.getArguments().size()) {
            throw new RuntimeException("Function '" + function.getName() + "' expects " + function.getParameters().size()
                    + " arguments, got " + expression.getArguments().size() + ".");
        }

        RuntimeEnvironment callEnvironment = new RuntimeEnvironment(function.getClosure());
        callEnvironment.defineFunction(function.getDeclaration());

        for (int i = 0; i < function.getParameters().size(); i++) {
            Parameter parameter = function.getParameters().get(i);
            Object argumentValue = evaluate(expression.getArguments().get(i));
            requireType(argumentValue, parameter.getType(),
                    "Cannot pass argument to parameter '" + parameter.getName() + "'.");
            callEnvironment.define(parameter.getName(), parameter.getType(), argumentValue);
        }

        try {
            executeBlock(function.getDeclaration().getBody().getStatements(), callEnvironment);
        } catch (ReturnSignal signal) {
            requireType(signal.getValue(), function.getReturnType(),
                    "Function '" + function.getName() + "' returned invalid value.");
            return signal.getValue();
        }

        throw new RuntimeException("Function '" + function.getName() + "' did not return a value.");
    }

    private Object evaluateArrayLiteral(ArrayLiteralExpression expression) {
        if (expression.getElements().isEmpty()) {
            throw new RuntimeException("Cannot evaluate empty array literal without an element type.");
        }

        Object firstValue = evaluate(expression.getElements().get(0));
        Type elementType = typeOf(firstValue);
        RuntimeEnvironment.ArrayValue arrayValue = new RuntimeEnvironment.ArrayValue(
                elementType,
                expression.getElements().size(),
                defaultValue(elementType)
        );
        arrayValue.set(0, firstValue);

        for (int i = 1; i < expression.getElements().size(); i++) {
            Object value = evaluate(expression.getElements().get(i));
            requireType(value, elementType, "Array literal element type mismatch.");
            arrayValue.set(i, value);
        }
        return arrayValue;
    }

    private Object evaluateArrayCreation(ArrayCreationExpression expression) {
        int size = asArrayIndex(evaluate(expression.getSize()), "Array size must be a non-negative integer.");
        return new RuntimeEnvironment.ArrayValue(
                expression.getElementType(),
                size,
                defaultValue(expression.getElementType())
        );
    }

    private Object evaluatePropertyAccess(PropertyAccessExpression expression) {
        RuntimeEnvironment.ArrayValue arrayValue = asArray(evaluate(expression.getTarget()));
        if ("length".equals(expression.getPropertyName())) {
            return (double) arrayValue.length();
        }
        throw new RuntimeException("Unsupported property '" + expression.getPropertyName() + "'.");
    }

    private Object evaluateBinary(BinaryExpression expression) {
        TokenType operator = expression.getOperator();

        if (operator == TokenType.AND) {
            boolean left = asBoolean(evaluate(expression.getLeft()));
            return left && asBoolean(evaluate(expression.getRight()));
        }
        if (operator == TokenType.OR) {
            boolean left = asBoolean(evaluate(expression.getLeft()));
            return left || asBoolean(evaluate(expression.getRight()));
        }

        Object left = evaluate(expression.getLeft());
        Object right = evaluate(expression.getRight());

        return switch (operator) {
            case PLUS -> evaluatePlus(left, right);
            case MINUS -> asNumber(left) - asNumber(right);
            case STAR -> asNumber(left) * asNumber(right);
            case SLASH -> asNumber(left) / asNumber(right);
            case LT -> asNumber(left) < asNumber(right);
            case LTEQ -> asNumber(left) <= asNumber(right);
            case GT -> asNumber(left) > asNumber(right);
            case GTEQ -> asNumber(left) >= asNumber(right);
            case EQEQ -> isEqual(left, right);
            case NEQ -> !isEqual(left, right);
            default -> throw new RuntimeException("Unsupported binary operator: " + operator);
        };
    }

    private Object evaluatePlus(Object left, Object right) {
        if (left instanceof Double leftNumber && right instanceof Double rightNumber) {
            return leftNumber + rightNumber;
        }
        if (left instanceof String leftString && right instanceof String rightString) {
            return leftString + rightString;
        }
        throw new RuntimeException("Operator '+' requires operands of the same type 'number' or 'string', got '"
                + typeOf(left) + "' and '" + typeOf(right) + "'.");
    }

    private double asNumber(Object value) {
        if (value instanceof Double number) {
            return number;
        }
        throw new RuntimeException("Expected value of type 'number', got '" + typeOf(value) + "'.");
    }

    private boolean asBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        throw new RuntimeException("Expected value of type 'bool', got '" + typeOf(value) + "'.");
    }

    private void requireType(Object value, Type expectedType, String message) {
        Type actualType = typeOf(value);
        if (!actualType.equals(expectedType)) {
            throw new RuntimeException(message + " Expected '" + expectedType + "', got '" + actualType + "'.");
        }
    }

    private Type typeOf(Object value) {
        if (value instanceof Double) {
            return Type.NUMBER;
        }
        if (value instanceof String) {
            return Type.STRING;
        }
        if (value instanceof Boolean) {
            return Type.BOOL;
        }
        if (value instanceof RuntimeEnvironment.ArrayValue arrayValue) {
            return Type.arrayOf(arrayValue.getElementType());
        }
        throw new RuntimeException("Unsupported runtime value type: " + value);
    }

    private boolean isEqual(Object left, Object right) {
        if (left instanceof RuntimeEnvironment.ArrayValue || right instanceof RuntimeEnvironment.ArrayValue) {
            throw new RuntimeException("Array equality is not supported.");
        }
        return Objects.equals(left, right);
    }

    private String formatValue(Object value) {
        if (value instanceof Double number && number == Math.rint(number)) {
            return Long.toString(number.longValue());
        }
        if (value instanceof RuntimeEnvironment.ArrayValue arrayValue) {
            StringBuilder builder = new StringBuilder("[");
            for (int i = 0; i < arrayValue.length(); i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(formatValue(arrayValue.get(i)));
            }
            builder.append(']');
            return builder.toString();
        }
        return String.valueOf(value);
    }

    private RuntimeEnvironment.ArrayValue asArray(Object value) {
        if (value instanceof RuntimeEnvironment.ArrayValue arrayValue) {
            return arrayValue;
        }
        throw new RuntimeException("Expected value of type 'array', got '" + typeOf(value) + "'.");
    }

    private int asArrayIndex(Object value, String message) {
        double number = asNumber(value);
        if (number < 0 || number != Math.rint(number) || number > Integer.MAX_VALUE) {
            throw new RuntimeException(message + " Got '" + number + "'.");
        }
        return (int) number;
    }

    private void checkBounds(RuntimeEnvironment.ArrayValue arrayValue, int index) {
        if (index < 0 || index >= arrayValue.length()) {
            throw new RuntimeException("Array index out of bounds: " + index + " for length " + arrayValue.length() + ".");
        }
    }

    private Object defaultValue(Type type) {
        if (Type.NUMBER.equals(type)) {
            return 0.0;
        }
        if (Type.STRING.equals(type)) {
            return "";
        }
        if (Type.BOOL.equals(type)) {
            return false;
        }
        throw new RuntimeException("Unsupported array element type: " + type);
    }

    private static final class ReturnSignal extends RuntimeException {
        private final Object value;

        private ReturnSignal(Object value) {
            super(null, null, false, false);
            this.value = value;
        }

        private Object getValue() {
            return value;
        }
    }
}
