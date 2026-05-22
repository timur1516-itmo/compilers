package ru.itmo.compiler.core.utils;

import ru.itmo.compiler.core.parser.ast.Type;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RandomProgramGenerator {
    private final Random random = new Random();
    private final String[] varNames = {"x", "y", "z", "alpha", "beta", "count", "total", "index", "sum"};
    private final List<VariableEntry> declaredVars = new ArrayList<>();
    private final String[] mathOps = {"+", "-", "*", "/"};
    private final String[] compareOps = {"==", "!=", "<", ">", "<=", ">="};
    private final String[] equalityOps = {"==", "!="};
    private final String[] logicOps = {"&&", "||"};

    public String generate(int statementCount) {
        declaredVars.clear();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            builder.append(generateVarDeclaration(0)).append("\n");
        }
        generateBlock(builder, statementCount, 0);
        return builder.toString();
    }

    public String generate() {
        return generate(10);
    }

    private void generateBlock(StringBuilder builder, int count, int indentLevel) {
        String indent = " ".repeat(indentLevel * 4);
        for (int i = 0; i < count; i++) {
            int statementType = random.nextInt(5);
            if (indentLevel > 2 && statementType > 2) {
                statementType = random.nextInt(3);
            }
            switch (statementType) {
                case 0:
                    builder.append(generateVarDeclaration(indentLevel)).append("\n");
                    break;
                case 1:
                    if (!declaredVars.isEmpty()) {
                        VariableEntry variable = getRandomVariable();
                        builder.append(indent)
                                .append(variable.name())
                                .append(" = ")
                                .append(generateExpression(variable.type(), 0))
                                .append(";\n");
                    } else {
                        builder.append(generateVarDeclaration(indentLevel)).append("\n");
                    }
                    break;
                case 2:
                    Type printType = randomType();
                    builder.append(indent)
                            .append("print ")
                            .append(generateExpression(printType, 0))
                            .append(";\n");
                    break;
                case 3:
                    builder.append(indent).append("if (").append(generateExpression(Type.BOOL, 0)).append(") {\n");
                    generateBlock(builder, random.nextInt(3) + 1, indentLevel + 1);
                    if (random.nextDouble() > 0.5) {
                        builder.append(indent).append("} else {\n");
                        generateBlock(builder, random.nextInt(2) + 1, indentLevel + 1);
                    }
                    builder.append(indent).append("}\n");
                    break;
                case 4:
                    builder.append(indent).append("while (").append(generateExpression(Type.BOOL, 0)).append(") {\n");
                    generateBlock(builder, random.nextInt(3) + 1, indentLevel + 1);
                    builder.append(indent).append("}\n");
                    break;
                default:
                    throw new IllegalStateException("Unexpected statement type: " + statementType);
            }
        }
    }

    private String generateVarDeclaration(int indentLevel) {
        String indent = " ".repeat(indentLevel * 4);
        String varName = getRandomUnusedName();
        Type type = randomType();
        declaredVars.add(new VariableEntry(varName, type));
        return indent + "var " + varName + ": " + type + " = " + generateExpression(type, 0) + ";";
    }

    private String generateExpression(Type expectedType, int depth) {
        if (depth > 2) {
            return generateSimpleExpression(expectedType);
        }

        if (random.nextDouble() > 0.6) {
            return generateSimpleExpression(expectedType);
        }

        if (Type.NUMBER.equals(expectedType)) {
            return generateNumberExpression(depth + 1);
        }
        if (Type.STRING.equals(expectedType)) {
            return generateStringExpression();
        }
        if (Type.BOOL.equals(expectedType)) {
            return generateBoolExpression(depth + 1);
        }
        throw new IllegalStateException("Unexpected type: " + expectedType);
    }

    private String generateSimpleExpression(Type expectedType) {
        if (Type.NUMBER.equals(expectedType)) {
            return random.nextBoolean() ? generateNumberLiteral() : getRandomVariableNameOfType(Type.NUMBER);
        }
        if (Type.STRING.equals(expectedType)) {
            return random.nextBoolean() ? generateStringLiteral() : getRandomVariableNameOfType(Type.STRING);
        }
        if (Type.BOOL.equals(expectedType)) {
            return random.nextBoolean() ? generateBoolLiteral() : getRandomVariableNameOfType(Type.BOOL);
        }
        throw new IllegalStateException("Unexpected type: " + expectedType);
    }

    private String generateNumberExpression(int depth) {
        if (random.nextDouble() > 0.5) {
            return generateSimpleExpression(Type.NUMBER);
        }

        String left = generateExpression(Type.NUMBER, depth);
        String right = generateExpression(Type.NUMBER, depth);
        String op = mathOps[random.nextInt(mathOps.length)];
        return left + " " + op + " " + right;
    }

    private String generateBoolExpression(int depth) {
        double choice = random.nextDouble();
        if (choice < 0.2) {
            return generateSimpleExpression(Type.BOOL);
        }
        if (choice < 0.4) {
            return "!" + generateExpression(Type.BOOL, depth);
        }
        if (choice < 0.7) {
            String left = generateExpression(Type.NUMBER, depth);
            String right = generateExpression(Type.NUMBER, depth);
            String op = compareOps[random.nextInt(compareOps.length)];
            if (random.nextBoolean()) {
                op = equalityOps[random.nextInt(equalityOps.length)];
            } else {
                op = new String[]{"<", ">", "<=", ">="}[random.nextInt(4)];
            }
            return left + " " + op + " " + right;
        }
        if (random.nextBoolean()) {
            String left = generateExpression(Type.STRING, depth);
            String right = generateExpression(Type.STRING, depth);
            String op = equalityOps[random.nextInt(equalityOps.length)];
            return left + " " + op + " " + right;
        }

        String left = generateExpression(Type.BOOL, depth);
        String right = generateExpression(Type.BOOL, depth);
        String op = logicOps[random.nextInt(logicOps.length)];
        return "(" + left + ") " + op + " (" + right + ")";
    }

    private String generateStringExpression() {
        return generateSimpleExpression(Type.STRING);
    }

    private String generateNumberLiteral() {
        return String.valueOf(random.nextInt(99) + 1);
    }

    private String generateStringLiteral() {
        return "\"" + new String[]{"hello", "world", "compiler", "type", "check"}[random.nextInt(5)] + "\"";
    }

    private String generateBoolLiteral() {
        return random.nextBoolean() ? "true" : "false";
    }

    private VariableEntry getRandomVariable() {
        return declaredVars.get(random.nextInt(declaredVars.size()));
    }

    private String getRandomVariableNameOfType(Type type) {
        List<VariableEntry> matchingVars = declaredVars.stream()
                .filter(variable -> variable.type().equals(type))
                .toList();
        if (matchingVars.isEmpty()) {
            if (Type.NUMBER.equals(type)) {
                return generateNumberLiteral();
            }
            if (Type.STRING.equals(type)) {
                return generateStringLiteral();
            }
            if (Type.BOOL.equals(type)) {
                return generateBoolLiteral();
            }
            throw new IllegalStateException("Unexpected type: " + type);
        }
        return matchingVars.get(random.nextInt(matchingVars.size())).name();
    }

    private String getRandomUnusedName() {
        List<String> unusedNames = new ArrayList<>();
        for (String varName : varNames) {
            boolean alreadyUsed = declaredVars.stream().anyMatch(variable -> variable.name().equals(varName));
            if (!alreadyUsed) {
                unusedNames.add(varName);
            }
        }

        if (unusedNames.isEmpty()) {
            return "tmp" + declaredVars.size();
        }
        return unusedNames.get(random.nextInt(unusedNames.size()));
    }

    private Type randomType() {
        Type[] types = {Type.NUMBER, Type.STRING, Type.BOOL};
        return types[random.nextInt(types.length)];
    }

    private record VariableEntry(String name, Type type) {
    }
}
