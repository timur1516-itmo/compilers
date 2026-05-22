package ru.itmo.compiler.core.utils;

import ru.itmo.compiler.core.parser.ast.*;

import java.util.List;

public class AstPrinter {

    public void print(List<Statement> statements) {
        System.out.println("Root (Program)");
        for (int i = 0; i < statements.size(); i++) {
            printNode(statements.get(i), "", i == statements.size() - 1);
        }
    }

    private void printNode(Object node, String indent, boolean isLast) {
        if (node == null) return;
        String marker = isLast ? "└── " : "├── ";
        System.out.print(indent + marker);
        String childIndent = indent + (isLast ? "    " : "│   ");

        if (node instanceof VarStatement) {
            VarStatement v = (VarStatement) node;
            System.out.println("VarStatement: " + v.getName() + " : " + v.getType());
            if (v.getInitializer() != null) {
                printNode(v.getInitializer(), childIndent, true);
            }
        } else if (node instanceof FunctionStatement) {
            FunctionStatement function = (FunctionStatement) node;
            System.out.println("FunctionStatement: " + function.getName() + " : " + function.getReturnType());
            for (int j = 0; j < function.getParameters().size(); j++) {
                printNode(function.getParameters().get(j), childIndent, false);
            }
            printNode(function.getBody(), childIndent, true);
        } else if (node instanceof Parameter) {
            Parameter parameter = (Parameter) node;
            System.out.println("Parameter: " + parameter.getName() + " : " + parameter.getType());
        } else if (node instanceof PrintStatement) {
            PrintStatement p = (PrintStatement) node;
            System.out.println("PrintStatement");
            printNode(p.getExpression(), childIndent, true);
        } else if (node instanceof ReturnStatement) {
            ReturnStatement r = (ReturnStatement) node;
            System.out.println("ReturnStatement");
            printNode(r.getValue(), childIndent, true);
        } else if (node instanceof IfStatement) {
            IfStatement i = (IfStatement) node;
            System.out.println("IfStatement");
            printNode(i.getCondition(), childIndent, false);
            printNode(i.getThenBranch(), childIndent, i.getElseBranch() == null);
            if (i.getElseBranch() != null) {
                printNode(i.getElseBranch(), childIndent, true);
            }
        } else if (node instanceof WhileStatement) {
            WhileStatement w = (WhileStatement) node;
            System.out.println("WhileStatement");
            printNode(w.getCondition(), childIndent, false);
            printNode(w.getBody(), childIndent, true);
        } else if (node instanceof BlockStatement) {
            BlockStatement b = (BlockStatement) node;
            System.out.println("BlockStatement");
            List<Statement> stmts = b.getStatements();
            for (int j = 0; j < stmts.size(); j++) {
                printNode(stmts.get(j), childIndent, j == stmts.size() - 1);
            }
        } else if (node instanceof ExpressionStatement) {
            ExpressionStatement e = (ExpressionStatement) node;
            System.out.println("ExpressionStatement");
            printNode(e.getExpression(), childIndent, true);
        } else if (node instanceof BinaryExpression) {
            BinaryExpression bin = (BinaryExpression) node;
            System.out.println("BinaryExpression: " + bin.getOperator());
            printNode(bin.getLeft(), childIndent, false);
            printNode(bin.getRight(), childIndent, true);
        } else if (node instanceof UnaryExpression) {
            UnaryExpression un = (UnaryExpression) node;
            System.out.println("UnaryExpression: " + un.getOperator());
            printNode(un.getRight(), childIndent, true);
        } else if (node instanceof AssignExpression) {
            AssignExpression assign = (AssignExpression) node;
            System.out.println("AssignExpression: " + assign.getName() + " =");
            printNode(assign.getValue(), childIndent, true);
        } else if (node instanceof ArrayAssignmentExpression arrayAssignment) {
            System.out.println("ArrayAssignmentExpression");
            printNode(arrayAssignment.getArray(), childIndent, false);
            printNode(arrayAssignment.getIndex(), childIndent, false);
            printNode(arrayAssignment.getValue(), childIndent, true);
        } else if (node instanceof ArrayAccessExpression arrayAccess) {
            System.out.println("ArrayAccessExpression");
            printNode(arrayAccess.getArray(), childIndent, false);
            printNode(arrayAccess.getIndex(), childIndent, true);
        } else if (node instanceof ArrayLiteralExpression arrayLiteral) {
            System.out.println("ArrayLiteralExpression");
            for (int j = 0; j < arrayLiteral.getElements().size(); j++) {
                printNode(arrayLiteral.getElements().get(j), childIndent, j == arrayLiteral.getElements().size() - 1);
            }
        } else if (node instanceof ArrayCreationExpression arrayCreation) {
            System.out.println("ArrayCreationExpression: " + arrayCreation.getElementType() + "[]");
            printNode(arrayCreation.getSize(), childIndent, true);
        } else if (node instanceof PropertyAccessExpression propertyAccess) {
            System.out.println("PropertyAccessExpression: ." + propertyAccess.getPropertyName());
            printNode(propertyAccess.getTarget(), childIndent, true);
        } else if (node instanceof CallExpression) {
            CallExpression call = (CallExpression) node;
            System.out.println("CallExpression: " + call.getFunctionName());
            for (int j = 0; j < call.getArguments().size(); j++) {
                printNode(call.getArguments().get(j), childIndent, j == call.getArguments().size() - 1);
            }
        } else if (node instanceof NumberExpression) {
            NumberExpression num = (NumberExpression) node;
            System.out.println("Number: " + num.getValue());
        } else if (node instanceof StringExpression) {
            StringExpression str = (StringExpression) node;
            System.out.println("String: \"" + str.getValue() + "\"");
        } else if (node instanceof BoolExpression) {
            BoolExpression bool = (BoolExpression) node;
            System.out.println("Bool: " + bool.getValue());
        } else if (node instanceof VariableExpression) {
            VariableExpression varExpr = (VariableExpression) node;
            System.out.println("Variable: " + varExpr.getName());
        } else {
            System.out.println("Unknown Node: " + node.getClass().getSimpleName());
        }
    }
}
