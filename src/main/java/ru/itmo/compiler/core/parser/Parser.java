package ru.itmo.compiler.core.parser;

import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.lexer.TokenType;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final List<Token> tokens;
    private int position;

    public Parser(Iterable<Token> tokens) {
        this.tokens = new ArrayList<>();
        for (Token t : tokens) {
            this.tokens.add(t);
        }
        this.position = 0;
    }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();
        while (!isAtEnd()) {
            statements.add(parseDeclaration());
        }
        return statements;
    }

    private Statement parseDeclaration() {
        if (match(TokenType.VAR)) return parseVarDeclaration();
        if (match(TokenType.FUN)) return parseFunctionDeclaration();
        return parseStatement();
    }

    private Statement parseStatement() {
        if (match(TokenType.IF)) return parseIfStatement();
        if (match(TokenType.WHILE)) return parseWhileStatement();
        if (match(TokenType.PRINT)) return parsePrintStatement();
        if (match(TokenType.RETURN)) return parseReturnStatement();
        if (match(TokenType.LBRACE)) return new BlockStatement(parseBlock());
        return parseExpressionStatement();
    }

    private Statement parseVarDeclaration() {
        Token name = consume(TokenType.ID, "Ожидается имя переменной.");
        consume(TokenType.COLON, "Ожидается ':' после имени переменной.");
        Type type = parseType();
        consume(TokenType.EQ, "Ожидается '=' после типа переменной.");
        Expression initializer = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после объявления переменной.");
        return new VarStatement(name.getValue(), type, initializer);
    }

    private Statement parseFunctionDeclaration() {
        Token name = consume(TokenType.ID, "Ожидается имя функции.");
        consume(TokenType.LPAREN, "Ожидается '(' после имени функции.");

        List<Parameter> parameters = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                Token parameterName = consume(TokenType.ID, "Ожидается имя параметра.");
                consume(TokenType.COLON, "Ожидается ':' после имени параметра.");
                Type parameterType = parseType();
                parameters.add(new Parameter(parameterName.getValue(), parameterType));
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Ожидается ')' после параметров функции.");
        consume(TokenType.COLON, "Ожидается ':' перед типом возвращаемого значения.");
        Type returnType = parseType();
        consume(TokenType.LBRACE, "Ожидается '{' перед телом функции.");

        return new FunctionStatement(
                name.getValue(),
                parameters,
                returnType,
                new BlockStatement(parseBlock())
        );
    }

    private Statement parseIfStatement() {
        consume(TokenType.LPAREN, "Ожидается '(' после 'if'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Ожидается ')' после условия 'if'.");
        Statement thenBranch = parseStatement();
        Statement elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseStatement();
        }
        return new IfStatement(condition, thenBranch, elseBranch);
    }

    private Statement parseWhileStatement() {
        consume(TokenType.LPAREN, "Ожидается '(' после 'while'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Ожидается ')' после условия 'while'.");
        Statement body = parseStatement();
        return new WhileStatement(condition, body);
    }

    private Statement parsePrintStatement() {
        Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после значения.");
        return new PrintStatement(value);
    }

    private Statement parseReturnStatement() {
        Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после return.");
        return new ReturnStatement(value);
    }

    private Statement parseExpressionStatement() {
        Expression expr = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после выражения.");
        return new ExpressionStatement(expr);
    }

    private List<Statement> parseBlock() {
        List<Statement> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add(parseDeclaration());
        }
        consume(TokenType.RBRACE, "Ожидается '}' после блока.");
        return statements;
    }

    private Expression parseExpression() {
        return parseAssignment();
    }

    private Expression parseAssignment() {
        Expression expr = parseLogicalOr();
        if (match(TokenType.EQ)) {
            Token equals = previous();
            Expression value = parseAssignment();
            if (expr instanceof VariableExpression varExpr) {
                return new AssignExpression(varExpr.getName(), value);
            }
            if (expr instanceof ArrayAccessExpression arrayAccessExpression) {
                return new ArrayAssignmentExpression(
                        arrayAccessExpression.getArray(),
                        arrayAccessExpression.getIndex(),
                        value
                );
            }
            throw new RuntimeException("[Parser Error] Line " + equals.getLine() + ": Недопустимая цель для присваивания.");
        }
        return expr;
    }

    private Expression parseLogicalOr() {
        Expression expr = parseLogicalAnd();
        while (match(TokenType.OR)) {
            TokenType op = previous().getType();
            Expression right = parseLogicalAnd();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseLogicalAnd() {
        Expression expr = parseEquality();
        while (match(TokenType.AND)) {
            TokenType op = previous().getType();
            Expression right = parseEquality();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseEquality() {
        Expression expr = parseComparison();
        while (match(TokenType.EQEQ, TokenType.NEQ)) {
            TokenType op = previous().getType();
            Expression right = parseComparison();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseComparison() {
        Expression expr = parseTerm();
        while (match(TokenType.LT, TokenType.LTEQ, TokenType.GT, TokenType.GTEQ)) {
            TokenType op = previous().getType();
            Expression right = parseTerm();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseTerm() {
        Expression expr = parseFactor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            TokenType op = previous().getType();
            Expression right = parseFactor();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseFactor() {
        Expression expr = parseUnary();
        while (match(TokenType.STAR, TokenType.SLASH)) {
            TokenType op = previous().getType();
            Expression right = parseUnary();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseUnary() {
        if (match(TokenType.EXCL, TokenType.MINUS)) {
            TokenType op = previous().getType();
            Expression right = parseUnary();
            return new UnaryExpression(op, right);
        }
        return parseCall();
    }

    private Expression parseCall() {
        Expression expr = parsePrimary();

        while (true) {
            if (match(TokenType.LPAREN)) {
                expr = finishCall(expr);
                continue;
            }
            if (match(TokenType.LBRACKET)) {
                Expression index = parseExpression();
                consume(TokenType.RBRACKET, "Ожидается ']' после индекса.");
                expr = new ArrayAccessExpression(expr, index);
                continue;
            }
            if (match(TokenType.DOT)) {
                Token property = consume(TokenType.ID, "Ожидается имя свойства после '.'.");
                expr = new PropertyAccessExpression(expr, property.getValue());
                continue;
            }
            break;
        }

        return expr;
    }

    private Expression finishCall(Expression callee) {
        if (!(callee instanceof VariableExpression variableExpression)) {
            Token token = previous();
            throw new RuntimeException("[Parser Error] Line " + token.getLine() + ": Недопустимый вызов функции.");
        }

        List<Expression> arguments = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                arguments.add(parseExpression());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Ожидается ')' после аргументов вызова.");
        return new CallExpression(variableExpression.getName(), arguments);
    }

    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            double value = Double.parseDouble(previous().getValue());
            return new NumberExpression(value);
        }
        if (match(TokenType.STRING)) {
            return new StringExpression(previous().getValue());
        }
        if (match(TokenType.TRUE)) {
            return new BoolExpression(true);
        }
        if (match(TokenType.FALSE)) {
            return new BoolExpression(false);
        }
        if (match(TokenType.NEW)) {
            Type elementType = parseBaseType();
            consume(TokenType.LBRACKET, "Ожидается '[' после типа массива.");
            Expression size = parseExpression();
            consume(TokenType.RBRACKET, "Ожидается ']' после размера массива.");
            return new ArrayCreationExpression(elementType, size);
        }
        if (match(TokenType.LBRACKET)) {
            List<Expression> elements = new ArrayList<>();
            if (!check(TokenType.RBRACKET)) {
                do {
                    elements.add(parseExpression());
                } while (match(TokenType.COMMA));
            }
            consume(TokenType.RBRACKET, "Ожидается ']' после литерала массива.");
            return new ArrayLiteralExpression(elements);
        }
        if (match(TokenType.ID)) {
            return new VariableExpression(previous().getValue());
        }
        if (match(TokenType.LPAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RPAREN, "Ожидается ')' после выражения.");
            return expr;
        }
        throw new RuntimeException("[Parser Error] Line " + peek().getLine() + ", Col " + peek().getColumn() + ": Ожидается выражение.");
    }

    private Type parseType() {
        Type type = parseBaseType();
        while (match(TokenType.LBRACKET)) {
            consume(TokenType.RBRACKET, "Ожидается ']' после типа массива.");
            type = Type.arrayOf(type);
        }
        return type;
    }

    private Type parseBaseType() {
        if (match(TokenType.TYPE_NUMBER)) {
            return Type.NUMBER;
        }
        if (match(TokenType.TYPE_STRING)) {
            return Type.STRING;
        }
        if (match(TokenType.TYPE_BOOL)) {
            return Type.BOOL;
        }
        Token token = peek();
        throw new RuntimeException("[Parser Error] Line " + token.getLine() + ", Col " + token.getColumn() + ": Ожидается тип number, string или bool.");
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().getType() == type;
    }

    private Token advance() {
        if (!isAtEnd()) position++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token previous() {
        return tokens.get(position - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        Token token = peek();
        throw new RuntimeException("[Parser Error] Line " + token.getLine() + ", Col " + token.getColumn() + ": " + message);
    }
}
