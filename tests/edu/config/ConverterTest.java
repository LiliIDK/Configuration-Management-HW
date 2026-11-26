package edu.config;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigInteger;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ConverterTest {
    private String convert(String input) {
        return YamlWriter.write(new Parser(input).parse());
    }

    @Test void numbersAndNames() {
        var result = new Parser("Ab_9=0B010 z=0b0 big=0b1" + "0".repeat(80)).parse();
        assertEquals(BigInteger.TWO, result.get("Ab_9"));
        assertEquals(BigInteger.ZERO, result.get("z"));
        assertEquals(BigInteger.ONE.shiftLeft(80), result.get("big"));
    }

    @Test void referencesKeepTheirTypesAtEveryDepth() {
        String source = "n=0b10 s=\"0b10\" a=array(@[n],@[s]) copy=@[a] b=array(array(@[copy]),array())";
        var fields = new Parser(source).parse();
        var pair = List.of(BigInteger.TWO, "0b10");
        assertEquals(pair, fields.get("copy"));
        assertEquals(List.of(List.of(pair), List.of()), fields.get("b"));
    }

    @Test void commentsAndQuotedText() {
        assertEquals("\"yes\": [\"Привет!\", \"\", \"C:\\\\tmp\", \"true\"]\n",
                convert("! комментарий\r\nyes=array(\"Привет!\", ! ещё\r\n\"\", \"C:\\tmp\", \"true\")! конец"));
        assertEquals("{}\n", convert("! только комментарий"));
    }

    @Test void rejectsMalformedInput() {
        for (String input : List.of("_x=0b1", "9x=0b1", "x-1=0b1", "я=0b1", "x 0b1",
                "x=12", "x=0b", "x=0b102", "x=\"abc", "x=array(0b1 0b0)",
                "x=array(0b1,)", "x=array(array()", "x=@[missing]", "x=@[]", "x=@[x",
                "x=@[y] y=0b1", "x=0b1 x=0b0", "x=true", "x=0b1?", "x=array(,0b1)")) {
            assertThrows(IllegalArgumentException.class, () -> convert(input), input);
        }
    }

    @Test void reportsPosition() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> convert("ok=0b1\r\nx=array(0b1 0b0)"));
        assertTrue(error.getMessage().contains("строка 2, столбец 13"));
    }

    @Test void examplesMatchExpectedYaml() throws Exception {
        for (String name : List.of("school", "server")) {
            Path base = Path.of("examples");
            String input = Files.readString(base.resolve(name + ".conf"));
            String expected = Files.readString(base.resolve(name + ".yaml")).replace("\r\n", "\n");
            assertEquals(expected, convert(input));
        }
    }

    @Test void cliWritesErrorsSeparately() throws Exception {
        var output = new ByteArrayOutputStream();
        var errors = new ByteArrayOutputStream();
        try (var out = new PrintStream(output, true, StandardCharsets.UTF_8);
             var err = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            assertEquals(2, Main.run(new String[0], out, err));
            Path file = Files.createTempFile("config-test", ".conf");
            try {
                Files.writeString(file, "ok=0b1\nbad=array(");
                assertEquals(1, Main.run(new String[]{"--input", file.toString()}, out, err));
                assertEquals(0, output.size());
                assertTrue(errors.toString(StandardCharsets.UTF_8).contains("строка 2"));
                Files.writeString(file, "port=0b10");
                assertEquals(0, Main.run(new String[]{"--input", file.toString()}, out, err));
                assertEquals("\"port\": 2\n", output.toString(StandardCharsets.UTF_8));
            } finally {
                Files.deleteIfExists(file);
            }
        }
    }
}
