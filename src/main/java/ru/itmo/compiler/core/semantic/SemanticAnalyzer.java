package ru.itmo.compiler.core.semantic;

import ru.itmo.compiler.core.lexer.TokenType;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class SemanticAnalyzer {

    private final List<String> errors = new ArrayList<>();
    private SemanticEnvironment environment = new SemanticEnvironment();
    private Type currentFunctionReturnType;

    public void analyze(Iterable<Statement> statements) {
        List<FunctionStatement> functions = new ArrayList<>();
        for (Statement statement : statements) {
            if (statement instanceof FunctionStatement functionStatement) {
                functions.add(functionStatement);
            }
        }

        for (FunctionStatement functionStatement : functions) {
            registerFunction(functionStatement);
        }

        for (Statement statement : statements) {
            visitStatement(statement);
        }
        reportUnusedVariables(environment);
    }

    public void visitStatement(Statement statement) {
        if (statement instanceof VarStatement varStatement) {
            Type initializerType = visitExpression(varStatement.getInitializer(), varStatement.getType());
            if (initializerType != null && !initializerType.equals(varStatement.getType())) {
                errors.add("Cannot assign value of type '" + initializerType + "' to variable '" + varStatement.getName()
                        + "' of type '" + varStatement.getType() + "'.");
            }
            if (!environment.defineVariable(varStatement.getName(), varStatement.getType())) {
                errors.add("Variable '" + varStatement.getName() + "' is already defined.");
            }
        } else if (statement instanceof FunctionStatement functionStatement) {
            analyzeFunction(functionStatement);
        } else if (statement instanceof PrintStatement printStatement) {
            visitExpression(printStatement.getExpression());
        } else if (statement instanceof ExpressionStatement expressionStatement) {
            visitExpression(expressionStatement.getExpression());
        } else if (statement instanceof ReturnStatement returnStatement) {
            if (currentFunctionReturnType == null) {
                errors.add("Return statement is only allowed inside a function.");
            } else {
                Type valueType = visitExpression(returnStatement.getValue(), currentFunctionReturnType);
                requireType(valueType, currentFunctionReturnType, "Return statement must match function return type.");
            }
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
        return visitExpression(expression, null);
    }

    private Type visitExpression(Expression expression, Type expectedType) {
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
            SemanticEnvironment.VariableInfo variableInfo = environment.resolveVariable(assignExpression.getName());
            Type targetType = variableInfo != null ? variableInfo.getType() : null;
            Type valueType = visitExpression(assignExpression.getValue(), targetType);
            if (variableInfo == null) {
                errors.add("Variable '" + assignExpression.getName() + "' is not defined.");
                return null;
            }
            if (valueType != null && !variableInfo.getType().equals(valueType)) {
                errors.add("Cannot assign value of type '" + valueType + "' to variable '" + assignExpression.getName()
                        + "' of type '" + variableInfo.getType() + "'.");
            }
            return variableInfo.getType();
        }
        if (expression instanceof ArrayAssignmentExpression arrayAssignmentExpression) {
            Type arrayType = visitExpression(arrayAssignmentExpression.getArray());
            if (!requireArrayType(arrayType, "Array assignment target must have an array type.")) {
                visitExpression(arrayAssignmentExpression.getIndex());
                visitExpression(arrayAssignmentExpression.getValue());
                return null;
            }

            Type indexType = visitExpression(arrayAssignmentExpression.getIndex());
            requireType(indexType, Type.NUMBER, "Array index must have type 'number'.");

            Type elementType = arrayType.getElementType();
            Type valueType = visitExpression(arrayAssignmentExpression.getValue(), elementType);
            requireType(valueType, elementType, "Assigned value must match array element type.");
            return elementType;
        }
        if (expression instanceof ArrayLiteralExpression arrayLiteralExpression) {
            return resolveArrayLiteralType(arrayLiteralExpression, expectedType);
        }
        if (expression instanceof ArrayCreationExpression arrayCreationExpression) {
            Type sizeType = visitExpression(arrayCreationExpression.getSize());
            requireType(sizeType, Type.NUMBER, "Array size must have type 'number'.");
            return Type.arrayOf(arrayCreationExpression.getElementType());
        }
        if (expression instanceof ArrayAccessExpression arrayAccessExpression) {
            Type arrayType = visitExpression(arrayAccessExpression.getArray());
            Type indexType = visitExpression(arrayAccessExpression.getIndex());
            requireType(indexType, Type.NUMBER, "Array index must have type 'number'.");
            if (!requireArrayType(arrayType, "Indexed expression must have an array type.")) {
                return null;
            }
            return arrayType.getElementType();
        }
        if (expression instanceof PropertyAccessExpression propertyAccessExpression) {
            Type targetType = visitExpression(propertyAccessExpression.getTarget());
            if (!"length".equals(propertyAccessExpression.getPropertyName())) {
                errors.add("Unsupported property '" + propertyAccessExpression.getPropertyName() + "'.");
                return null;
            }
            if (!requireArrayType(targetType, "Property 'length' is only available on arrays.")) {
                return null;
            }
            return Type.NUMBER;
        }
        if (expression instanceof CallExpression callExpression) {
            return visitCallExpression(callExpression);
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

    private Type visitCallExpression(CallExpression callExpression) {
        SemanticEnvironment.FunctionInfo functionInfo = environment.resolveFunction(callExpression.getFunctionName());
        if (functionInfo == null) {
            errors.add("Function '" + callExpression.getFunctionName() + "' is not defined.");
            for (Expression argument : callExpression.getArguments()) {
                visitExpression(argument);
            }
            return null;
        }

        List<Type> parameterTypes = functionInfo.getParameterTypes();
        if (parameterTypes.size() != callExpression.getArguments().size()) {
            errors.add("Function '" + callExpression.getFunctionName() + "' expects " + parameterTypes.size()
                    + " arguments, got " + callExpression.getArguments().size() + ".");
        }

        int count = Math.min(parameterTypes.size(), callExpression.getArguments().size());
        for (int i = 0; i < count; i++) {
            Type expectedType = parameterTypes.get(i);
            Type actualType = visitExpression(callExpression.getArguments().get(i), expectedType);
            if (actualType != null && !actualType.equals(expectedType)) {
                errors.add("Argument " + (i + 1) + " of function '" + callExpression.getFunctionName()
                        + "' must have type '" + expectedType + "', got '" + actualType + "'.");
            }
        }
        for (int i = count; i < callExpression.getArguments().size(); i++) {
            visitExpression(callExpression.getArguments().get(i));
        }

        return functionInfo.getReturnType();
    }

    private Type resolveArrayLiteralType(ArrayLiteralExpression arrayLiteralExpression, Type expectedType) {
        Type expectedElementType = null;
        if (expectedType != null && expectedType.isArray()) {
            expectedElementType = expectedType.getElementType();
        }

        Type resolvedElementType = expectedElementType;
        for (Expression element : arrayLiteralExpression.getElements()) {
            Type actualElementType = visitExpression(element, expectedElementType);
            if (actualElementType == null) {
                continue;
            }
            if (resolvedElementType == null) {
                resolvedElementType = actualElementType;
                continue;
            }
            if (!resolvedElementType.equals(actualElementType)) {
                errors.add("Array literal elements must have the same type, got '" + resolvedElementType
                        + "' and '" + actualElementType + "'.");
            }
        }

        if (resolvedElementType == null) {
            errors.add("Cannot infer type of empty array literal.");
            return null;
        }
        return Type.arrayOf(resolvedElementType);
    }

    private boolean requireArrayType(Type type, String message) {
        if (type == null) {
            return false;
        }
        if (!type.isArray()) {
            errors.add(message + " Got '" + type + "'.");
            return false;
        }
        return true;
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
                if (leftType == Type.STRING && rightType == Type.STRING) {
                    return Type.STRING;
                }
                if (leftType == Type.NUMBER && rightType == Type.NUMBER) {
                    return Type.NUMBER;
                }
                errors.add("Operator '" + operator + "' requires operands of type 'number' or 'string', got '" + leftType
                        + "' and '" + rightType + "'.");
                return null;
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
                if (leftType.isArray() || rightType.isArray()) {
                    errors.add("Operator '" + operator + "' does not support array operands.");
                    return null;
                }
                if (leftType.equals(rightType)) {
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
        if (actualType != null && !actualType.equals(expectedType)) {
            errors.add(message + " Got '" + actualType + "'.");
        }
    }

    private void registerFunction(FunctionStatement functionStatement) {
        List<Type> parameterTypes = functionStatement.getParameters()
                .stream()
                .map(Parameter::getType)
                .collect(Collectors.toList());

        if (!environment.defineFunction(functionStatement.getName(), parameterTypes, functionStatement.getReturnType())) {
            errors.add("Function '" + functionStatement.getName() + "' is already defined.");
        }
    }

    private void analyzeFunction(FunctionStatement functionStatement) {
        SemanticEnvironment previousEnvironment = environment;
        Type previousReturnType = currentFunctionReturnType;
        environment = new SemanticEnvironment(previousEnvironment);
        currentFunctionReturnType = functionStatement.getReturnType();

        for (Parameter parameter : functionStatement.getParameters()) {
            if (!environment.defineVariable(parameter.getName(), parameter.getType())) {
                errors.add("Parameter '" + parameter.getName() + "' is already defined in function '"
                        + functionStatement.getName() + "'.");
            }
        }

        visitStatement(functionStatement.getBody());

        if (!alwaysReturns(functionStatement.getBody())) {
            errors.add("Function '" + functionStatement.getName() + "' must return a value on all execution paths.");
        }

        environment = previousEnvironment;
        currentFunctionReturnType = previousReturnType;
    }

    private boolean alwaysReturns(Statement statement) {
        if (statement instanceof ReturnStatement) {
            return true;
        }
        if (statement instanceof BlockStatement blockStatement) {
            for (Statement innerStatement : blockStatement.getStatements()) {
                if (alwaysReturns(innerStatement)) {
                    return true;
                }
            }
            return false;
        }
        if (statement instanceof IfStatement ifStatement) {
            return ifStatement.getElseBranch() != null
                    && alwaysReturns(ifStatement.getThenBranch())
                    && alwaysReturns(ifStatement.getElseBranch());
        }
        return false;
    }

    private void reportUnusedVariables(SemanticEnvironment env) {
        for (String name : env.getUnusedVariablesInCurrentScope()) {
            errors.add("Variable '" + name + "' is defined but never used.");
        }
    }
}
