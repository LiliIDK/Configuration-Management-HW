package edu.config;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Конвертер учебного конфигурационного языка в YAML. */
public class Main {
    private static final int EXPECTED_ARGUMENT_COUNT = 2;
    private static final int INVALID_ARGUMENTS = 2;
    private static final int FAILURE = 1;
    private static final int SUCCESS = 0;

    /** Запускает конвертер с аргументами командной строки. */
    public static void main(String[] args) {
        System.exit(run(args, new PrintStream(System.out, true, StandardCharsets.UTF_8), System.err));
    }

    /** Читает входной файл и выводит YAML или сообщение об ошибке. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != EXPECTED_ARGUMENT_COUNT || !args[0].equals("--input")) {
            err.println("Запуск: java -jar config-tool.jar --input <путь>");
            return INVALID_ARGUMENTS;
        }
        try {
            String source = Files.readString(Path.of(args[1]));
            var constants = new Parser(source).parse();
            out.print(YamlWriter.write(constants));
            return SUCCESS;
        } catch (IOException | IllegalArgumentException e) {
            err.println(args[1] + ": " + e.getMessage());
            return FAILURE;
        }
    }
}
