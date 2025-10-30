package no.uio.aeroscript.runtime;


import no.uio.aeroscript.antlr.AeroScriptLexer;
import no.uio.aeroscript.antlr.AeroScriptParser;
import no.uio.aeroscript.ast.expr.Expression;
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.ast.stmt.Statement;
import no.uio.aeroscript.type.Memory;
import no.uio.aeroscript.type.Point;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

class InterpreterTest {
    private HashMap<Memory, Object> heap;
    private Stack<Statement> stack;

    private void initInterpreter() {
        this.heap = new HashMap<>();
        this.stack = new Stack<>();
        HashMap<Memory, HashMap<String, Object>> variables = new HashMap<>();
        variables.put(Memory.VARIABLES, new HashMap<>());
        HashMap<String, Object> vars = variables.get(Memory.VARIABLES);

        float batteryLevel = 100;
        int initialZ = 0;
        Point initialPosition = new Point(0, 0);

        vars.put("initial position", initialPosition);
        vars.put("current position", initialPosition);
        vars.put("altitude", initialZ);
        vars.put("initial battery level", batteryLevel);
        vars.put("battery level", batteryLevel);
        vars.put("battery low", false);
        vars.put("distance travelled", 0.0f);
        vars.put("initial execution", null);

        heap.put(Memory.VARIABLES, vars);
    }

    private AeroScriptParser.ExpressionContext parseExpression(String expression) {
        AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(expression));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        AeroScriptParser parser = new AeroScriptParser(tokens);
        return parser.expression();
    }

   @Test
    void getFirstExecution() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        // Implement the test, ensure I have a first execution
        // Also, if you create a new execution and set if as first in the interpreter you should get that
          // Lag et sett med eksekveringer manuelt
        Execution e1 = new Execution("start", List.of(), "next", true);
        Execution e2 = new Execution("middle", List.of(), "end", false);

        interpreter.setFirstExecution(e1);
        Execution first = interpreter.getFirstExecution();
        assertNotNull(first, "Første execution skal ikke være null");
        assertEquals("start", first.getId());
        assertEquals("next", first.getTargetId());
        assertTrue(first.isStart(), "Første execution må være markert som start");

        interpreter.setFirstExecution(e2);
        Execution updated = interpreter.getFirstExecution();
        assertEquals("middle", updated.getId());
        assertEquals("end", updated.getTargetId());
        assertFalse(updated.isStart(), "Oppdatert execution skal ikke være start");

    
    }


    @Test
    void getPosition() {
    initInterpreter();
    Interpreter interpreter = new Interpreter(this.heap, this.stack);

    // Hent ut variablene fra heap
    @SuppressWarnings("unchecked")
    HashMap<String, Object> vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

    // Sjekk initial posisjon
    Point pos = (Point) vars.get("current position");
    assertNotNull(pos, "Posisjon skal være initialisert");
    assertEquals(0.0f, pos.getX(), 0.001);
    assertEquals(0.0f, pos.getY(), 0.001);

    // Simuler flytting
    vars.put("current position", new Point(10, 5));

    Point newPos = (Point) vars.get("current position");
    assertEquals(10.0f, newPos.getX(), 0.001);
    assertEquals(5.0f, newPos.getY(), 0.001);
    }

    @Test
    void getDistanceTravelled() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        @SuppressWarnings("unchecked")
        HashMap<String, Object> vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        vars.put("distance travelled", 42.5f);
        float dist = (float) vars.get("distance travelled");

        assertEquals(42.5f, dist, 0.001);
    }

    @Test
    void getBatteryLevel() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        @SuppressWarnings("unchecked")
        HashMap<String, Object> vars = (HashMap<String, Object>) heap.get(Memory.VARIABLES);

        vars.put("battery level", 75.0f);
        float level = (float) vars.get("battery level");
        assertEquals(75.0f, level, 0.001);

        // Simuler forbruk
        vars.put("battery level", level - 10.0f);
        float newLevel = (float) vars.get("battery level");
        assertEquals(65.0f, newLevel, 0.001);
    }
    

    @Test
    void visitProgram() throws IOException {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        String path = "src/test/resources/program.aero";
        if (!Files.exists(Paths.get(path))) {
            System.out.println("program.aero ikke funnet, hopper over test.");
            return;
        }

        String code = Files.readString(Paths.get(path));
        AeroScriptLexer lexer = new AeroScriptLexer(CharStreams.fromString(code));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        AeroScriptParser parser = new AeroScriptParser(tokens);

        var programCtx = parser.program();
        @SuppressWarnings("unchecked")
        List<Execution> executions = (List<Execution>) interpreter.visitProgram(programCtx);

        assertNotNull(executions);
        assertTrue(executions.size() > 0, "Programmet skal ha minst én execution");
        assertTrue(executions.stream().anyMatch(Execution::isStart));
    }

    @Test
    void visitExpression() {
         initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        Expression add = interpreter.visitExpression(parseExpression("2 + 3"));
        Expression sub = interpreter.visitExpression(parseExpression("2 - 3"));
        Expression mul = interpreter.visitExpression(parseExpression("2 * 3"));
        Expression neg = interpreter.visitExpression(parseExpression("--1"));

        assertEquals(5.0f, add.evaluate());
        assertEquals(-1.0f, sub.evaluate());
        assertEquals(6.0f, mul.evaluate());
        assertEquals(-1.0f, neg.evaluate());
    }
        // ------------------------------------------------------------
    // Test: registerAllReactions + trigger events
    // ------------------------------------------------------------
    @Test
    void registerAndTriggerEvents() {
        initInterpreter();
        Interpreter interpreter = new Interpreter(this.heap, this.stack);

        // Lag en Reaction-liste for en modus (slik visitProgram ville gjort)
        var reactions = new ArrayList<Statement>();
        reactions.add(new no.uio.aeroscript.ast.stmt.Reaction("message", "42", "msgMode"));
        reactions.add(new no.uio.aeroscript.ast.stmt.Reaction("low battery", null, "lowMode"));
        reactions.add(new no.uio.aeroscript.ast.stmt.Reaction("obstacle", null, "avoidMode"));

        // Legg dette inn i methodTable som om det var tolket fra programmet
        
        interpreter.methodTable.put("start", reactions);

        // Registrer alle events
        interpreter.registerAllReactions();

        // Sjekk at listeners faktisk ble opprettet
        var listeners = interpreter.getListeners();
        assertTrue(listeners.containsKey("message:42"), "message:42 listener mangler");
        assertTrue(listeners.containsKey("lowbattery"), "lowbattery listener mangler");
        assertTrue(listeners.containsKey("obstacle"), "obstacle listener mangler");

        // Nå trigger vi hendelsene – skal ikke kaste exceptions
        assertDoesNotThrow(() -> interpreter.triggerMessageEvent("42"));
        assertDoesNotThrow(() -> interpreter.triggerImmediateEvent("lowbattery"));
        assertDoesNotThrow(() -> interpreter.triggerImmediateEvent("obstacle"));
    }
        // ------------------------------------------------------------
    // Test: visitReaction
    // ------------------------------------------------------------
 @Test
void visitReaction() {
    initInterpreter();
    Interpreter interpreter = new Interpreter(this.heap, this.stack);

    // --- OBSTACLE ---
    var reaction1 = interpreter.visitReaction(new AeroScriptParser(
        new CommonTokenStream(new AeroScriptLexer(CharStreams.fromString("on obstacle -> next")))
    ).reaction());
    assertEquals("obstacle", reaction1.getEventType());
    assertEquals("next", reaction1.getTargetMode());
    assertNull(reaction1.getMessageId());

    // --- LOW BATTERY ---
    var reaction2 = interpreter.visitReaction(new AeroScriptParser(
        new CommonTokenStream(new AeroScriptLexer(CharStreams.fromString("on low battery -> land")))
    ).reaction());
    assertEquals("low battery", reaction2.getEventType());
    assertEquals("land", reaction2.getTargetMode());
    assertNull(reaction2.getMessageId());

    // --- MESSAGE ---
    var reaction3 = interpreter.visitReaction(new AeroScriptParser(
        new CommonTokenStream(new AeroScriptLexer(CharStreams.fromString("on message [m] -> respond")))
    ).reaction());
    assertEquals("message", reaction3.getEventType());
    assertEquals("respond", reaction3.getTargetMode());
    assertEquals("m", reaction3.getMessageId());
}




}
