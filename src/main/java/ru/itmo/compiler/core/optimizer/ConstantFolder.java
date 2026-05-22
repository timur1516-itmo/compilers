package ru.itmo.compiler.core.optimizer;

import ru.itmo.compiler.core.lexer.TokenType;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ConstantFolder {

    public List<Statement> fold(List<Statement> statements) {
        List<Statement> foldedStatements = new ArrayList<>(statements.size());
        for (Statement statement : statements) {
            foldedStatements.add(foldStatement(statement));
        }
        return foldedStatements;
    }

    private Statement foldStatement(Statement statement) {
        if (statement instanceof VarStatement varStatement) {
            return new VarStatement(varStatement.getName(), varStatement.getType(), foldExpression(varStatement.getInitializer()));
        }
        if (statement instanceof FunctionStatement functionStatement) {
            return new FunctionStatement(
                    functionStatement.getName(),
                    functionStatement.getParameters(),
                    functionStatement.getReturnType(),
                    (BlockStatement) foldStatement(functionStatement.getBody())
            );
        }
        if (statement instanceof PrintStatement printStatement) {
            return new PrintStatement(foldExpression(printStatement.getExpression()));
        }
        if (statement instanceof ExpressionStatement expressionStatement) {
            return new ExpressionStatement(foldExpression(expressionStatement.getExpression()));
        }
        if (statement instanceof ReturnStatement returnStatement) {
            return new ReturnStatement(foldExpression(returnStatement.getValue()));
        }
        if (statement instanceof BlockStatement blockStatement) {
            List<Statement> foldedStatements = new ArrayList<>(blockStatement.getStatements().size());
            for (Statement innerStatement : blockStatement.getStatements()) {
                foldedStatements.add(foldStatement(innerStatement));
            }
            return new BlockStatement(foldedStatements);
        }
        if (statement instanceof IfStatement ifStatement) {
            return new IfStatement(
                    foldExpression(ifStatement.getCondition()),
                    foldStatement(ifStatement.getThenBranch()),
                    ifStatement.getElseBranch() != null ? foldStatement(ifStatement.getElseBranch()) : null
            );
        }
        if (statement instanceof WhileStatement whileStatement) {
            return new WhileStatement(
                    foldExpression(whileStatement.getCondition()),
                    foldStatement(whileStatement.getBody())
            );
        }
        return statement;
    }

    private Expression foldExpression(Expression expression) {
        if (expression instanceof BinaryExpression binaryExpression) {
            Expression left = foldExpression(binaryExpression.getLeft());
            Expression right = foldExpression(binaryExpression.getRight());
            LiteralValue foldedValue = tryFoldBinary(binaryExpression.getOperator(), left, right);
            return foldedValue != null ? foldedValue.toExpression() : new BinaryExpression(left, binaryExpression.getOperator(), right);
        }
        if (expression instanceof UnaryExpression unaryExpression) {
            Expression right = foldExpression(unaryExpression.getRight());
            LiteralValue foldedValue = tryFoldUnary(unaryExpression.getOperator(), right);
            return foldedValue != null ? foldedValue.toExpression() : new UnaryExpression(unaryExpression.getOperator(), right);
        }
        if (expression instanceof CallExpression callExpression) {
            List<Expression> foldedArguments = new ArrayList<>(callExpression.getArguments().size());
            for (Expression argument : callExpression.getArguments()) {
                foldedArguments.add(foldExpression(argument));
            }
            return new CallExpression(callExpression.getFunctionName(), foldedArguments);
        }
        if (expression instanceof AssignExpression assignExpression) {
            return new AssignExpression(assignExpression.getName(), foldExpression(assignExpression.getValue()));
        }
        return expression;
    }

    private LiteralValue tryFoldBinary(TokenType operator, Expression leftExpression, Expression rightExpression) {
        LiteralValue left = LiteralValue.fromExpression(leftExpression);
        LiteralValue right = LiteralValue.fromExpression(rightExpression);
        if (left == null || right == null) {
            return null;
        }

        return switch (operator) {
            case PLUS -> foldPlus(left, right);
            case MINUS -> left.isNumber() && right.isNumber()
                    ? LiteralValue.number(left.asNumber() - right.asNumber())
                    : null;
            case STAR -> left.isNumber() && right.isNumber()
                    ? LiteralValue.number(left.asNumber() * right.asNumber())
                    : null;
            case SLASH -> left.isNumber() && right.isNumber() && right.asNumber() != 0
                    ? LiteralValue.number(left.asNumber() / right.asNumber())
                    : null;
            case LT -> left.isNumber() && right.isNumber()
                    ? LiteralValue.bool(left.asNumber() < right.asNumber())
                    : null;
            case LTEQ -> left.isNumber() && right.isNumber()
                    ? LiteralValue.bool(left.asNumber() <= right.asNumber())
                    : null;
            case GT -> left.isNumber() && right.isNumber()
                    ? LiteralValue.bool(left.asNumber() > right.asNumber())
                    : null;
            case GTEQ -> left.isNumber() && right.isNumber()
                    ? LiteralValue.bool(left.asNumber() >= right.asNumber())
                    : null;
            case EQEQ -> left.type() == right.type()
                    ? LiteralValue.bool(Objects.equals(left.value(), right.value()))
                    : null;
            case NEQ -> left.type() == right.type()
                    ? LiteralValue.bool(!Objects.equals(left.value(), right.value()))
                    : null;
            case AND -> left.isBool() && right.isBool()
                    ? LiteralValue.bool(left.asBool() && right.asBool())
                    : null;
            case OR -> left.isBool() && right.isBool()
                    ? LiteralValue.bool(left.asBool() || right.asBool())
                    : null;
            default -> null;
        };
    }

    private LiteralValue foldPlus(LiteralValue left, LiteralValue right) {
        if (left.isNumber() && right.isNumber()) {
            return LiteralValue.number(left.asNumber() + right.asNumber());
        }
        if (left.isString() && right.isString()) {
            return LiteralValue.string(left.asString() + right.asString());
        }
        return null;
    }

    private LiteralValue tryFoldUnary(TokenType operator, Expression expression) {
        LiteralValue literalValue = LiteralValue.fromExpression(expression);
        if (literalValue == null) {
            return null;
        }

        return switch (operator) {
            case MINUS -> literalValue.isNumber() ? LiteralValue.number(-literalValue.asNumber()) : null;
            case EXCL -> literalValue.isBool() ? LiteralValue.bool(!literalValue.asBool()) : null;
            default -> null;
        };
    }

    private record LiteralValue(Type type, Object value) {
        private static LiteralValue fromExpression(Expression expression) {
            if (expression instanceof NumberExpression numberExpression) {
                return number(numberExpression.getValue());
            }
            if (expression instanceof StringExpression stringExpression) {
                return string(stringExpression.getValue());
            }
            if (expression instanceof BoolExpression boolExpression) {
                return bool(boolExpression.getValue());
            }
            return null;
        }

        private static LiteralValue number(double value) {
            return new LiteralValue(Type.NUMBER, value);
        }

        private static LiteralValue string(String value) {
            return new LiteralValue(Type.STRING, value);
        }

        private static LiteralValue bool(boolean value) {
            return new LiteralValue(Type.BOOL, value);
        }

        private boolean isNumber() {
            return type == Type.NUMBER;
        }

        private boolean isString() {
            return type == Type.STRING;
        }

        private boolean isBool() {
            return type == Type.BOOL;
        }

        private double asNumber() {
            return (Double) value;
        }

        private String asString() {
            return (String) value;
        }

        private boolean asBool() {
            return (Boolean) value;
        }

        private Expression toExpression() {
            return switch (type) {
                case NUMBER -> new NumberExpression(asNumber());
                case STRING -> new StringExpression(asString());
                case BOOL -> new BoolExpression(asBool());
            };
        }
    }
}
