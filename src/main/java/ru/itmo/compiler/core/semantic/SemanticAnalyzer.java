package ru.itmo.compiler.core.semantic;

import ru.itmo.compiler.core.lexer.TokenType;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SemanticAnalyzer {

    private final List<String> errors = new ArrayList<>();
    private SemanticEnvironment environment = new SemanticEnvironment();

    public void analyze(Iterable<Statement> statements) {
        for (Statement statement : statements) {
            visitStatement(statement);
        }
        reportUnusedVariables(environment);
    }

    public void visitStatement(Statement statement) {
        if (statement instanceof VarStatement varStatement) {
            Type initializerType = visitExpression(varStatement.getInitializer());
            if (initializerType != null && initializerType != varStatement.getType()) {
                errors.add("Cannot assign value of type '" + initializerType + "' to variable '" + varStatement.getName()
                        + "' of type '" + varStatement.getType() + "'.");
            }
            if (!environment.defineVariable(varStatement.getName(), varStatement.getType())) {
                errors.add("Variable '" + varStatement.getName() + "' is already defined.");
            }
        } else if (statement instanceof PrintStatement printStatement) {
            visitExpression(printStatement.getExpression());
        } else if (statement instanceof ExpressionStatement expressionStatement) {
            visitExpression(expressionStatement.getExpression());
        } else if (statement instanceof BlockStatement blockStatement) {
            SemanticEnvironment previousEnvironment = environment;
            environment = new SemanticEnvironment(previousEnvironment);

            for (Statement innerStatement : blockStatement.getStatements()) {
                visitStatement(innerStatement);
            }

            reportUnusedVariables(environment);
            environment = previousEnvironment;
        } else if (statement instanceof IfStatement ifStatement) {
            Type conditionType = visitExpression(ifStatement.getCondition());
            requireType(conditionType, Type.BOOL, "Condition of if statement must have type 'bool'.");
            visitStatement(ifStatement.getThenBranch());
            if (ifStatement.getElseBranch() != null) {
                visitStatement(ifStatement.getElseBranch());
            }
        } else if (statement instanceof WhileStatement whileStatement) {
            Type conditionType = visitExpression(whileStatement.getCondition());
            requireType(conditionType, Type.BOOL, "Condition of while statement must have type 'bool'.");
            visitStatement(whileStatement.getBody());
        } else {
            errors.add("Unsupported statement type: " + statement.getClass().getSimpleName());
        }
    }

    public Type visitExpression(Expression expression) {
        if (expression instanceof NumberExpression) {
            return Type.NUMBER;
        }
        if (expression instanceof StringExpression) {
            return Type.STRING;
        }
        if (expression instanceof BoolExpression) {
            return Type.BOOL;
        }
        if (expression instanceof VariableExpression variableExpression) {
            SemanticEnvironment.VariableInfo variableInfo = environment.resolveVariable(variableExpression.getName());
            if (variableInfo == null) {
                errors.add("Variable '" + variableExpression.getName() + "' is not defined.");
                return null;
            }
            environment.markVariableUsed(variableExpression.getName());
            return variableInfo.getType();
        }
        if (expression instanceof AssignExpression assignExpression) {
            Type valueType = visitExpression(assignExpression.getValue());
            SemanticEnvironment.VariableInfo variableInfo = environment.resolveVariable(assignExpression.getName());
            if (variableInfo == null) {
                errors.add("Variable '" + assignExpression.getName() + "' is not defined.");
                return null;
            }
            if (valueType != null && variableInfo.getType() != valueType) {
                errors.add("Cannot assign value of type '" + valueType + "' to variable '" + assignExpression.getName()
                        + "' of type '" + variableInfo.getType() + "'.");
            }
            return variableInfo.getType();
        }
        if (expression instanceof BinaryExpression binaryExpression) {
            Type leftType = visitExpression(binaryExpression.getLeft());
            Type rightType = visitExpression(binaryExpression.getRight());
            return resolveBinaryExpressionType(binaryExpression.getOperator(), leftType, rightType);
        }
        if (expression instanceof UnaryExpression unaryExpression) {
            Type operandType = visitExpression(unaryExpression.getRight());
            return resolveUnaryExpressionType(unaryExpression.getOperator(), operandType);
        }

        errors.add("Unsupported expression type: " + expression.getClass().getSimpleName());
        return null;
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    private Type resolveBinaryExpressionType(TokenType operator, Type leftType, Type rightType) {
        if (leftType == null || rightType == null) {
            return null;
        }

        switch (operator) {
            case PLUS:
            case MINUS:
            case STAR:
            case SLASH:
                if (leftType == Type.NUMBER && rightType == Type.NUMBER) {
                    return Type.NUMBER;
                }
                errors.add("Operator '" + operator + "' requires operands of type 'number', got '" + leftType
                        + "' and '" + rightType + "'.");
                return null;
            case LT:
            case LTEQ:
            case GT:
            case GTEQ:
                if (leftType == Type.NUMBER && rightType == Type.NUMBER) {
                    return Type.BOOL;
                }
                errors.add("Operator '" + operator + "' requires operands of type 'number', got '" + leftType
                        + "' and '" + rightType + "'.");
                return null;
            case AND:
            case OR:
                if (leftType == Type.BOOL && rightType == Type.BOOL) {
                    return Type.BOOL;
                }
                errors.add("Operator '" + operator + "' requires operands of type 'bool', got '" + leftType
                        + "' and '" + rightType + "'.");
                return null;
            case EQEQ:
            case NEQ:
                if (leftType == rightType) {
                    return Type.BOOL;
                }
                errors.add("Operator '" + operator + "' requires operands of the same type, got '" + leftType
                        + "' and '" + rightType + "'.");
                return null;
            default:
                errors.add("Unsupported binary operator: " + operator);
                return null;
        }
    }

    private Type resolveUnaryExpressionType(TokenType operator, Type operandType) {
        if (operandType == null) {
            return null;
        }

        switch (operator) {
            case MINUS:
                if (operandType == Type.NUMBER) {
                    return Type.NUMBER;
                }
                errors.add("Unary operator '-' requires operand of type 'number', got '" + operandType + "'.");
                return null;
            case EXCL:
                if (operandType == Type.BOOL) {
                    return Type.BOOL;
                }
                errors.add("Unary operator '!' requires operand of type 'bool', got '" + operandType + "'.");
                return null;
            default:
                errors.add("Unsupported unary operator: " + operator);
                return null;
        }
    }

    private void requireType(Type actualType, Type expectedType, String message) {
        if (actualType != null && actualType != expectedType) {
            errors.add(message + " Got '" + actualType + "'.");
        }
    }

    private void reportUnusedVariables(SemanticEnvironment env) {
        for (String name : env.getUnusedVariablesInCurrentScope()) {
            errors.add("Variable '" + name + "' is defined but never used.");
        }
    }
}
