package no.uio.aeroscript;

import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.runtime.Interpreter;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import no.uio.aeroscript.ast.stmt.Statement;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.misc.ParseCancellationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        System.setProperty("org.jline.terminal.dumb", "true");

        // --- FILBANEN ---
        String path = "src/test/resources/program.aero"; // Du kan endre denne til ønsket fil
        System.out.println("📂 Laster program fra: " + path);

        // --- OPPSETT AV MINNE ---
        HashMap<Memory, Object> heap = new HashMap<>();
        Stack<Statement> stack = new Stack<>();

        float initialBattery = 100.0f;
        Point initialPosition = new Point(0.0f, 0.0f);

        heap.put(Memory.BATTERY, initialBattery);
        heap.put(Memory.ALTITUDE, 0.0f);
        heap.put(Memory.DISTANCE, 0.0f);
        heap.put(Memory.INITIAL_MODE, "AUTO");
        heap.put(Memory.VARIABLES, new HashMap<>());

        System.out.printf("🚁 Startposisjon: (%.1f, %.1f), Batteri: %.1f%%%n",
                initialPosition.getX(), initialPosition.getY(), initialBattery);

        try {
            // --- LES INN FILEN ---
            String content = new String(Files.readAllBytes(Paths.get(path)));
            System.out.println("✅ Fil lastet inn, starter parsing...\n");

            // --- PARSE MED ANTLR ---
            AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(content));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            AeroScriptParser parser = new AeroScriptParser(tokens);
            AeroScriptParser.ProgramContext programContext = parser.program();

            // --- INITIALISER INTERPRETER ---
            Interpreter interpreter = new Interpreter(heap, stack);
            ArrayList<Execution> executions = interpreter.visitProgram(programContext);

            System.out.println("🔧 Parser ferdig — kjører droneprogram...\n");

            // --- KJØR PROGRAMMET ---
            interpreter.executeProgram(executions);

            // --- RESULTATER ETTER KJØRING ---
            float finalBattery = ((Number) heap.get(Memory.BATTERY)).floatValue();
            float finalAltitude = ((Number) heap.get(Memory.ALTITUDE)).floatValue();
            float totalDistance = ((Number) heap.get(Memory.DISTANCE)).floatValue();

            System.out.println("\n=============================");
            System.out.println("🏁  DRONEFLYVNING FULLFØRT");
            System.out.println("=============================");
            System.out.printf("🔋 Batterinivå: %.1f%%%n", finalBattery);
            System.out.printf("📏 Distanse fløyet: %.1f m%n", totalDistance);
            System.out.printf("🛫 Slutthøyde: %.1f m%n", finalAltitude);
            System.out.println("=============================");

        } catch (ParseCancellationException e) {
            System.err.println("❌ Parserfeil: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("❌ Feil ved lesing av fil: " + e.getMessage());
        }
    }
}
