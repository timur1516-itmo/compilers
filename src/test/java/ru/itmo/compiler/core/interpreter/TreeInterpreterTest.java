package ru.itmo.compiler.core.interpreter;

import org.junit.jupiter.api.Test;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.optimizer.ConstantFolder;
import ru.itmo.compiler.core.parser.Parser;
import ru.itmo.compiler.core.parser.ast.Statement;
import ru.itmo.compiler.core.semantic.SemanticAnalyzer;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Test
    void supportsStringConcatenationAtCompileTimeAndRuntime() {
        String source = """
                var prefix: string = "hello";
                var folded: string = "ab" + "cd";
                var runtime: string = prefix + " world";
                print folded;
                print runtime;
                """;

        assertProgramOutput(source, "abcd\nhello world\n");
    }

    @Test
    void executesFunctionCallsAndReturnsValues() {
        String source = """
                fun sum(a: number, b: number): number {
                    return a + b;
                }

                var result: number = sum(2, 5);
                print result;
                """;

        assertProgramOutput(source, "7\n");
    }

    @Test
    void supportsRecursiveFunctions() {
        String source = """
                fun fact(n: number): number {
                    if (n == 0) {
                        return 1;
                    }
                    return n * fact(n - 1);
                }

                print fact(5);
                """;

        assertProgramOutput(source, "120\n");
    }

    @Test
    void reportsSemanticErrorsForInvalidFunctionUsage() {
        String source = """
                fun sum(a: number, b: number): number {
                    return a + b;
                }

                var x: number = sum(1, true);
                return x;
                """;

        List<Statement> statements = parse(source);
        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(statements);

        assertFalse(analyzer.getErrors().isEmpty());
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("Argument 2 of function 'sum'")));
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("Return statement is only allowed inside a function.")));
    }

    @Test
    void requiresFunctionToReturnOnAllExecutionPaths() {
        String source = """
                fun choose(flag: bool): number {
                    if (flag) {
                        return 1;
                    }
                }
                """;

        List<Statement> statements = parse(source);
        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(statements);

        assertTrue(analyzer.getErrors().stream().anyMatch(error ->
                error.contains("Function 'choose' must return a value on all execution paths.")));
    }

    @Test
    void supportsArrayCreationMutationLengthAndReferencePassing() {
        String source = """
                fun update(values: number[]): number[] {
                    values[1] = values[1] + 5;
                    return values;
                }

                var items: number[] = new number[3];
                items[0] = 7;
                var alias: number[] = update(items);
                print items[0];
                print items[1];
                print alias.length;
                """;

        assertProgramOutput(source, "7\n5\n3\n");
    }

    @Test
    void supportsArrayLiteralsAndDefaultValues() {
        String source = """
                var numbers: number[] = [1, 2, 3];
                var strings: string[] = new string[2];
                var flags: bool[] = new bool[2];
                print numbers[2];
                print strings[0];
                print flags[1];
                """;

        assertProgramOutput(source, "3\n\nfalse\n");
    }

    @Test
    void throwsRuntimeErrorForOutOfBoundsArrayAccess() {
        String source = """
                var items: number[] = [1, 2];
                print items[2];
                """;

        List<Statement> statements = fold(parse(source));
        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(statements);
        assertTrue(analyzer.getErrors().isEmpty(), () -> "Unexpected semantic errors: " + analyzer.getErrors());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        TreeInterpreter interpreter = new TreeInterpreter(new PrintStream(output, true, StandardCharsets.UTF_8));
        RuntimeException exception = assertThrows(RuntimeException.class, () -> interpreter.interpret(statements));
        assertTrue(exception.getMessage().contains("Array index out of bounds"));
    }

    private void assertProgramOutput(String source, String expectedOutput) {
        List<Statement> statements = fold(parse(source));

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

    private List<Statement> fold(List<Statement> statements) {
        ConstantFolder constantFolder = new ConstantFolder();
        return constantFolder.fold(statements);
    }
}
