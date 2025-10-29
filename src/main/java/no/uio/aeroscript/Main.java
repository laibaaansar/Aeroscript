package no.uio.aeroscript;

import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.runtime.Interpreter;
import no.uio.aeroscript.runtime.REPL;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        // Enkel terminalinnstilling for JLine
        System.setProperty("org.jline.terminal.dumb", "true");

        // --- Arg parsing ---
        if (args.length < 1) {
            System.err.println("Usage: java -jar aeroscript.jar <path to file> [-b <battery level>] [-p <x> <y>]");
            System.exit(1);
        }

        String path = args[0];
        float batteryLevel = 100.0f;
        Point initialPosition = new Point(0.0f, 0.0f);

        // Robust, enkel flagg-parsing
        int i = 1;
        while (i < args.length) {
            String flag = args[i];
            if ("-b".equals(flag) && i + 1 < args.length) {
                batteryLevel = Float.parseFloat(args[i + 1]);
                i += 2;
            } else if ("-p".equals(flag) && i + 2 < args.length) {
                float x = Float.parseFloat(args[i + 1]);
                float y = Float.parseFloat(args[i + 2]);
                initialPosition = new Point(x, y);
                i += 3;
            } else {
                System.err.println("Unknown or incomplete flag near: " + flag);
                System.exit(1);
                return;
            }
        }

        // --- Heap og stack ---
        HashMap<Memory, Object> heap = new HashMap<>();
        Stack<Statement> stack = new Stack<>();

        // Sett opp konsistent state for Interpreter (matcher din Interpreter-kode)
        heap.put(Memory.ALTITUDE, 0f);
        heap.put(Memory.BATTERY, batteryLevel);
        heap.put(Memory.DISTANCE, 0f);
        heap.put(Memory.INITIAL_MODE, null);

        // I tillegg: legg en variabel-mappe om du vil bruke den andre strukturen også
        HashMap<String, Object> vars = new HashMap<>();
        vars.put("initial position", initialPosition);
        vars.put("current position", initialPosition);
        vars.put("battery level", batteryLevel);
        vars.put("initial battery level", batteryLevel);
        vars.put("distance travelled", 0.0f);
        vars.put("altitude", 0.0f);
        heap.put(Memory.VARIABLES, vars);

        try {
            String content = new String(Files.readAllBytes(Paths.get(path)));

            // --- Parser ---
            AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(content));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            AeroScriptParser parser = new AeroScriptParser(tokens);
            AeroScriptParser.ProgramContext programContext = parser.program();

            // --- Interpreter ---
            Interpreter interpreter = new Interpreter(heap, stack);

            // Bygg AST (Executions) via visitor
            ArrayList<Execution> executions = interpreter.visitProgram(programContext);
            if (executions.isEmpty()) {
                System.err.println("No modes found in program.");
                System.exit(1);
            }

            // Finn start-mode (-> prefix), fallback til første hvis ingen er markert
            Execution startExec = null;
            for (Execution e : executions) {
                if (e.isStart()) { startExec = e; break; }
            }
            if (startExec == null) startExec = executions.get(0);
            interpreter.setFirstExecution(startExec);

            // Registrer reactions (bygger listeners-map i Interpreter)
            interpreter.registerAllReactions();

            // Kjør kun start-mode (og eventuelle fallthroughs); ikke alle modes på en gang
            ArrayList<Execution> startOnly = new ArrayList<>();
            startOnly.add(startExec);
            interpreter.executeProgram((List<Execution>) startOnly);

            // --- REPL ---
            REPL repl = new REPL(heap, interpreter.getListeners(), interpreter.getFirstExecution());
            System.out.println("Welcome to the AeroScript REPL!");
            while (!repl.isTerminating()) {
                // JLine leser én linje og sender til REPL.command
                System.setProperty("org.jline.terminal", "jline.UnsupportedTerminal");
                LineReader reader = LineReaderBuilder.builder().build();

                String next = reader.readLine("MO> ");
                if (next == null) break;
                next = next.trim();
                if (next.isEmpty()) continue;

                String cmd;
                String param = "";
                int sp = next.indexOf(' ');
                if (sp > 0) {
                    cmd = next.substring(0, sp).trim();
                    param = next.substring(sp + 1).trim();
                } else {
                    cmd = next;
                }

                repl.command(cmd, param);
            }

            // --- Oppsummering (enkelt og robust) ---
            float finalBattery = (heap.get(Memory.BATTERY) instanceof Number)
                    ? ((Number) heap.get(Memory.BATTERY)).floatValue() : batteryLevel;

            float finalAltitude = (heap.get(Memory.ALTITUDE) instanceof Number)
                    ? ((Number) heap.get(Memory.ALTITUDE)).floatValue() : 0f;

            float distance = (heap.get(Memory.DISTANCE) instanceof Number)
                    ? ((Number) heap.get(Memory.DISTANCE)).floatValue() : 0f;

            Point finalPos = initialPosition;
            Object varsObj = heap.get(Memory.VARIABLES);
            if (varsObj instanceof HashMap) {
                Object cp = ((HashMap<?, ?>) varsObj).get("current position");
                if (cp instanceof Point) finalPos = (Point) cp;
            }

            System.out.println("\n--- Simulation Summary ---");
            System.out.printf("Initial position : (%.2f, %.2f)%n", initialPosition.getX(), initialPosition.getY());
            System.out.printf("Final position   : (%.2f, %.2f)%n", finalPos.getX(), finalPos.getY());
            System.out.printf("Initial battery  : %.1f%%%n", batteryLevel);
            System.out.printf("Final battery    : %.1f%%%n", finalBattery);
            System.out.printf("Altitude         : %.1f m%n", finalAltitude);
            System.out.printf("Distance travelled: %.1f m%n", distance);

            System.out.println("Execution complete!");

        } catch (ParseCancellationException e) {
            System.err.println("Parser error: " + e.getMessage());
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}
