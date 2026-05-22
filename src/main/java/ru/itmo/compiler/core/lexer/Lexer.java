package ru.itmo.compiler.core.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lexer {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<String, TokenType>() {{
        put("var", TokenType.VAR);
        put("fun", TokenType.FUN);
        put("return", TokenType.RETURN);
        put("number", TokenType.TYPE_NUMBER);
        put("string", TokenType.TYPE_STRING);
        put("bool", TokenType.TYPE_BOOL);
        put("true", TokenType.TRUE);
        put("false", TokenType.FALSE);
        put("print", TokenType.PRINT);
        put("if", TokenType.IF);
        put("else", TokenType.ELSE);
        put("while", TokenType.WHILE);
        put("new", TokenType.NEW);
    }};
    private static final Map<String, TokenType> OPERATORS = new HashMap<String, TokenType>() {{
        put("==", TokenType.EQEQ);
        put("!=", TokenType.NEQ);
        put("<=", TokenType.LTEQ);
        put(">=", TokenType.GTEQ);
        put("&&", TokenType.AND);
        put("||", TokenType.OR);
        put(":", TokenType.COLON);
        put(",", TokenType.COMMA);
        put(".", TokenType.DOT);
        put("+", TokenType.PLUS);
        put("-", TokenType.MINUS);
        put("*", TokenType.STAR);
        put("/", TokenType.SLASH);
        put("=", TokenType.EQ);
        put("<", TokenType.LT);
        put(">", TokenType.GT);
        put("!", TokenType.EXCL);
        put("(", TokenType.LPAREN);
        put(")", TokenType.RPAREN);
        put("[", TokenType.LBRACKET);
        put("]", TokenType.RBRACKET);
        put("{", TokenType.LBRACE);
        put("}", TokenType.RBRACE);
        put(";", TokenType.SEMICOLON);
    }};
    private final String input;
    private int position;
    private int line = 1;
    private int column = 1;

    public Lexer(String input) {
        this.input = input != null ? input : "";
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (position < input.length()) {
            char current = peek();
            if (Character.isWhitespace(current)) {
                next();
                continue;
            }
            if (Character.isDigit(current)) {
                tokens.add(readNumber());
                continue;
            }
            if (current == '"') {
                tokens.add(readString());
                continue;
            }
            if (Character.isLetter(current)) {
                tokens.add(readWord());
                continue;
            }
            tokens.add(readOperatorOrPunctuation());
        }
        tokens.add(new Token(TokenType.EOF, "\0", position, line, column));
        return tokens;
    }

    private Token readNumber() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        while (Character.isDigit(peek())) {
            next();
        }
        String text = input.substring(startPos, position);
        return new Token(TokenType.NUMBER, text, startPos, startLine, startCol);
    }

    private Token readWord() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        while (Character.isLetterOrDigit(peek())) {
            next();
        }
        String text = input.substring(startPos, position);
        TokenType type = KEYWORDS.containsKey(text) ? KEYWORDS.get(text) : TokenType.ID;
        return new Token(type, text, startPos, startLine, startCol);
    }

    private Token readString() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        next();

        StringBuilder value = new StringBuilder();
        while (position < input.length() && peek() != '"') {
            char current = next();
            if (current == '\n') {
                throw new RuntimeException("[Lexer Error] Unterminated string literal at Line " + startLine + ", Column " + startCol);
            }
            value.append(current);
        }

        if (peek() != '"') {
            throw new RuntimeException("[Lexer Error] Unterminated string literal at Line " + startLine + ", Column " + startCol);
        }

        next();
        return new Token(TokenType.STRING, value.toString(), startPos, startLine, startCol);
    }

    private Token readOperatorOrPunctuation() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        if (position + 1 < input.length()) {
            String twoChars = input.substring(position, position + 2);
            if (OPERATORS.containsKey(twoChars)) {
                next();
                next();
                return new Token(OPERATORS.get(twoChars), twoChars, startPos, startLine, startCol);
            }
        }
        String oneChar = String.valueOf(input.charAt(position));
        if (OPERATORS.containsKey(oneChar)) {
            next();
            return new Token(OPERATORS.get(oneChar), oneChar, startPos, startLine, startCol);
        }
        char badChar = peek();
        throw new RuntimeException("[Lexer Error] Unexpected character '" + badChar + "' at Line " + startLine + ", Column " + startCol);
    }

    private char peek() {
        return position >= input.length() ? '\0' : input.charAt(position);
    }

    private char next() {
        if (position >= input.length()) {
            return '\0';
        }
        char current = input.charAt(position++);
        if (current == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return current;
    }
}
