package ru.itmo.compiler.core.semantic;

import org.junit.jupiter.api.Test;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.parser.Parser;
import ru.itmo.compiler.core.parser.ast.Statement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemanticAnalyzerTest {

    @Test
    void acceptsArrayOperationsAndFunctionBoundaries() {
        SemanticAnalyzer analyzer = analyze("""
                fun update(values: number[]): number[] {
                    values[0] = values[0] + 1;
                    return values;
                }

                var items: number[] = [1, 2, 3];
                var result: number[] = update(items);
                print result.length;
                """);

        assertTrue(analyzer.getErrors().isEmpty(), () -> "Unexpected semantic errors: " + analyzer.getErrors());
    }

    @Test
    void rejectsInvalidArrayTypingAndComparison() {
        SemanticAnalyzer analyzer = analyze("""
                var items: number[] = [1, true];
                var wrongIndex: number = items[false];
                var wrongSize: string[] = new string[true];
                print items == items;
                """);

        assertFalse(analyzer.getErrors().isEmpty());
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("Array literal elements must have the same type")));
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("Array index must have type 'number'")));
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("Array size must have type 'number'")));
        assertTrue(analyzer.getErrors().stream().anyMatch(error -> error.contains("does not support array operands")));
    }

    private SemanticAnalyzer analyze(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        List<Statement> statements = parser.parse();

        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(statements);
        return analyzer;
    }
}
