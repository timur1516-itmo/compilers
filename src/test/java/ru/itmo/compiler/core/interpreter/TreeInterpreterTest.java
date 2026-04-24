package ru.itmo.compiler.core.interpreter;

import org.junit.jupiter.api.Test;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.parser.Parser;
import ru.itmo.compiler.core.parser.ast.Statement;
import ru.itmo.compiler.core.semantic.SemanticAnalyzer;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeInterpreterTest {

    @Test
    void executesArithmeticAssignmentsAndPrintsResult() {
        String source = """
                var x: number = 2;
                x = x + 5;
                print x;
                """;

        assertProgramOutput(source, "7\n");
    }

    @Test
    void respectsBlockScopesAndVariableShadowing() {
        String source = """
                var x: number = 1;
                {
                    var x: number = 10;
                    print x;
                }
                print x;
                """;

        assertProgramOutput(source, "10\n1\n");
    }

    @Test
    void executesIfElseAndWhileStatements() {
        String source = """
                var x: number = 0;
                while (x < 3) {
                    print x;
                    x = x + 1;
                }
                if (x == 3) {
                    print "done";
                } else {
                    print "fail";
                }
                """;

        assertProgramOutput(source, "0\n1\n2\ndone\n");
    }

    @Test
    void shortCircuitsLogicalOperators() {
        String source = """
                var flag: bool = false;
                var other: bool = true;
                flag && (other = false);
                print other;
                other || (flag = true);
                print flag;
                """;

        assertProgramOutput(source, "true\nfalse\n");
    }

    @Test
    void printsBooleansAndStrings() {
        String source = """
                var ok: bool = !false;
                var text: string = "hello";
                print ok;
                print text;
                """;

        assertProgramOutput(source, "true\nhello\n");
    }

    private void assertProgramOutput(String source, String expectedOutput) {
        List<Statement> statements = parse(source);

        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(statements);
        assertTrue(analyzer.getErrors().isEmpty(), () -> "Unexpected semantic errors: " + analyzer.getErrors());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        TreeInterpreter interpreter = new TreeInterpreter(new PrintStream(output, true, StandardCharsets.UTF_8));
        interpreter.interpret(statements);

        assertEquals(expectedOutput, output.toString(StandardCharsets.UTF_8));
    }

    private List<Statement> parse(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return parser.parse();
    }
}
