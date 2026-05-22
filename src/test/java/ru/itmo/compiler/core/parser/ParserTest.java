package ru.itmo.compiler.core.parser;

import org.junit.jupiter.api.Test;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ParserTest {

    @Test
    void parsesArrayTypesAndLiterals() {
        List<Statement> statements = parse("""
                var items: number[] = [1, 2, 3];
                """);

        VarStatement varStatement = assertInstanceOf(VarStatement.class, statements.get(0));
        assertEquals(Type.arrayOf(Type.NUMBER), varStatement.getType());

        ArrayLiteralExpression arrayLiteral = assertInstanceOf(ArrayLiteralExpression.class, varStatement.getInitializer());
        assertEquals(3, arrayLiteral.getElements().size());
    }

    @Test
    void parsesArrayCreationIndexAssignmentAndLengthProperty() {
        List<Statement> statements = parse("""
                var items: number[] = new number[2 + 3];
                items[1] = 7;
                print items.length;
                """);

        VarStatement declaration = assertInstanceOf(VarStatement.class, statements.get(0));
        ArrayCreationExpression creation = assertInstanceOf(ArrayCreationExpression.class, declaration.getInitializer());
        assertEquals(Type.NUMBER, creation.getElementType());

        ExpressionStatement assignmentStatement = assertInstanceOf(ExpressionStatement.class, statements.get(1));
        ArrayAssignmentExpression assignment = assertInstanceOf(ArrayAssignmentExpression.class, assignmentStatement.getExpression());
        assertInstanceOf(VariableExpression.class, assignment.getArray());
        assertInstanceOf(NumberExpression.class, assignment.getValue());

        PrintStatement printStatement = assertInstanceOf(PrintStatement.class, statements.get(2));
        PropertyAccessExpression propertyAccess = assertInstanceOf(PropertyAccessExpression.class, printStatement.getExpression());
        assertEquals("length", propertyAccess.getPropertyName());
    }

    private List<Statement> parse(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return parser.parse();
    }
}
