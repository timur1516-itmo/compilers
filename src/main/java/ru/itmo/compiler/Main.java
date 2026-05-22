package ru.itmo.compiler;

import ru.itmo.compiler.core.interpreter.TreeInterpreter;
import ru.itmo.compiler.core.lexer.Lexer;
import ru.itmo.compiler.core.lexer.Token;
import ru.itmo.compiler.core.optimizer.ConstantFolder;
import ru.itmo.compiler.core.parser.Parser;
import ru.itmo.compiler.core.parser.ast.Statement;
import ru.itmo.compiler.core.semantic.SemanticAnalyzer;
import ru.itmo.compiler.core.utils.AstPrinter;
import ru.itmo.compiler.core.utils.RandomProgramGenerator;

import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        execute("""
                fun sum(a: number, b: number): number {
                    return a + b;
                }
                
                var result: number = sum(2, 5);
                print result;
                """);
        runRandomFlow();
    }

    private static void runRandomFlow() {
        RandomProgramGenerator generator = new RandomProgramGenerator();
        Scanner scanner = new Scanner(System.in);

        boolean exit = false;
        while (!exit) {
            System.out.println("Нажмите Enter для генерации новой программы или 'q' для выхода.");
            String line = scanner.nextLine();
            if ("q".equalsIgnoreCase(line.trim())) {
                exit = true;
                continue;
            }
            String randomCode = generator.generate(10);

        }
    }

    private static void execute(String source) {
        System.out.println(source);

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        List<Statement> statements = parser.parse();

        System.out.println("Успешно распарсено: " + statements.size() + " инструкций на верхнем уровне.");

        System.out.println("AST до constant folding:");
        AstPrinter astPrinter = new AstPrinter();
        astPrinter.print(statements);

        ConstantFolder constantFolder = new ConstantFolder();
        List<Statement> optimizedStatements = constantFolder.fold(statements);

        System.out.println("AST после constant folding:");
        astPrinter.print(optimizedStatements);

        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        semanticAnalyzer.analyze(optimizedStatements);

        if (!semanticAnalyzer.getErrors().isEmpty()) {
            System.out.println("Обнаружены ошибки семантического анализа:");
            for (String error : semanticAnalyzer.getErrors()) {
                System.out.println("- " + error);
            }
        } else {
            System.out.println("Семантический анализ прошел успешно, ошибок не обнаружено.");
            System.out.println("Результат выполнения:");
            TreeInterpreter interpreter = new TreeInterpreter(System.out);
            interpreter.interpret(optimizedStatements);
        }
    }
}
