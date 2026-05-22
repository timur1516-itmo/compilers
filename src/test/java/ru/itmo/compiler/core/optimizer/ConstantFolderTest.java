package ru.itmo.compiler.core.optimizer;

import org.junit.jupiter.api.Test;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.parser.Parser;
import ru.itmo.compiler.core.parser.ast.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ConstantFolderTest {

    private final ConstantFolder constantFolder = new ConstantFolder();

    @Test
    void foldsNumericExpressionsMadeOnlyOfLiterals() {
        List<Statement> statements = fold("""
                var result: number = 2 + 3 * 4;
                """);

        VarStatement varStatement = assertInstanceOf(VarStatement.class, statements.get(0));
        NumberExpression initializer = assertInstanceOf(NumberExpression.class, varStatement.getInitializer());
        assertEquals(14.0, initializer.getValue());
    }

    @Test
    void foldsStringConcatenationMadeOnlyOfLiterals() {
        List<Statement> statements = fold("""
                var text: string = "ab" + "cd";
                """);

        VarStatement varStatement = assertInstanceOf(VarStatement.class, statements.get(0));
        StringExpression initializer = assertInstanceOf(StringExpression.class, varStatement.getInitializer());
        assertEquals("abcd", initializer.getValue());
    }

    @Test
    void foldsBooleanExpressionsMadeOnlyOfLiterals() {
        List<Statement> statements = fold("""
                var flag: bool = !(true && false);
                """);

        VarStatement varStatement = assertInstanceOf(VarStatement.class, statements.get(0));
        BoolExpression initializer = assertInstanceOf(BoolExpression.class, varStatement.getInitializer());
        assertEquals(true, initializer.getValue());
    }

    @Test
    void foldsOnlyConstantSubexpressionsWhenVariablesArePresent() {
        List<Statement> statements = fold("""
                var x: number = 10;
                var y: number = x + (2 + 3);
                """);

        VarStatement varStatement = assertInstanceOf(VarStatement.class, statements.get(1));
        BinaryExpression initializer = assertInstanceOf(BinaryExpression.class, varStatement.getInitializer());
        assertInstanceOf(VariableExpression.class, initializer.getLeft());
        NumberExpression right = assertInstanceOf(NumberExpression.class, initializer.getRight());
        assertEquals(5.0, right.getValue());
    }

    @Test
    void foldsArgumentsInsideCallsWithoutEvaluatingTheCallItself() {
        List<Statement> statements = fold("""
                fun sum(a: number, b: number): number {
                    return a + b;
                }

                print sum(2 + 3, 4 * 5);
                """);

        PrintStatement printStatement = assertInstanceOf(PrintStatement.class, statements.get(1));
        CallExpression callExpression = assertInstanceOf(CallExpression.class, printStatement.getExpression());
        NumberExpression firstArgument = assertInstanceOf(NumberExpression.class, callExpression.getArguments().get(0));
        NumberExpression secondArgument = assertInstanceOf(NumberExpression.class, callExpression.getArguments().get(1));
        assertEquals(5.0, firstArgument.getValue());
        assertEquals(20.0, secondArgument.getValue());
    }

    @Test
    void foldsExpressionsInsideArraySyntax() {
        List<Statement> statements = fold("""
                var items: number[] = [1 + 2, 3 * 4];
                var other: number[] = new number[2 + 3];
                print items[1 + 1];
                """);

        VarStatement literalStatement = assertInstanceOf(VarStatement.class, statements.get(0));
        ArrayLiteralExpression arrayLiteral = assertInstanceOf(ArrayLiteralExpression.class, literalStatement.getInitializer());
        NumberExpression first = assertInstanceOf(NumberExpression.class, arrayLiteral.getElements().get(0));
        NumberExpression second = assertInstanceOf(NumberExpression.class, arrayLiteral.getElements().get(1));
        assertEquals(3.0, first.getValue());
        assertEquals(12.0, second.getValue());

        VarStatement creationStatement = assertInstanceOf(VarStatement.class, statements.get(1));
        ArrayCreationExpression creationExpression = assertInstanceOf(ArrayCreationExpression.class, creationStatement.getInitializer());
        NumberExpression size = assertInstanceOf(NumberExpression.class, creationExpression.getSize());
        assertEquals(5.0, size.getValue());

        PrintStatement printStatement = assertInstanceOf(PrintStatement.class, statements.get(2));
        ArrayAccessExpression accessExpression = assertInstanceOf(ArrayAccessExpression.class, printStatement.getExpression());
        NumberExpression index = assertInstanceOf(NumberExpression.class, accessExpression.getIndex());
        assertEquals(2.0, index.getValue());
    }

    private List<Statement> fold(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return constantFolder.fold(parser.parse());
    }
}
