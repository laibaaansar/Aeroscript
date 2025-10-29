package no.uio.aeroscript.runtime;
/* 
import no.uio.aeroscript.ast.stmt.Execution;
import no.uio.aeroscript.type.Memory;

import java.time.Duration;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;


// Enkel kommandokapsling for REPL

class Command {
    private final String name;
    private final REPL repl;
    private final Function<String, Boolean> command;
    private final String help;
    private final boolean requiresParameter;
    private final String parameterHelp;

    public Command(String name, REPL repl, Function<String, Boolean> command,
                   String help, boolean requiresParameter, String parameterHelp) {
        this.name = name;
        this.repl = repl;
        this.command = command;
        this.help = help;
        this.requiresParameter = requiresParameter;
        this.parameterHelp = parameterHelp;
    }

    public String getName() { return name; }
    public String getHelp() { return help; }
    public boolean isRequiresParameter() { return requiresParameter; }
    public String getParameterHelp() { return parameterHelp; }

    public boolean execute(String param) {
        if (requiresParameter && Objects.equals(param, "")) {
            System.out.println(name + " requires a parameter: " + parameterHelp);
            return false;
        }
        return command.apply(param);
    }
}

public class REPL {
    private final HashMap<Memory, Object> heap;
    private final HashMap<String, Command> commands = new HashMap<>();
    private final Map<String, Runnable> listeners;
    private final Execution initialExecution; // ikke brukt direkte til trigging; beholdes for evt. visning/debug
    private boolean terminating = false;

    public REPL(HashMap<Memory, Object> heap, Map<String, Runnable> listeners, Execution initialExecution) {
        this.heap = heap;
        this.listeners = listeners;
        this.initialExecution = initialExecution;
        initCommands();
    }

    public boolean isTerminating() {
        return terminating;
    }

    private void printRepl(String str) {
        System.out.println("MO-out> " + str);
    }

    /**
     * Kjør én REPL-kommando.
     * @param str   selve kommandonavnet (f.eks. "message", "obstacle", "exit")
     * @param param parameter etter kommandoen (f.eks. "launch" for "message launch")
     */
    public boolean command(String str, String param) {
        LocalTime start = LocalTime.now();
        boolean result;

        if (str.equals("help")) {
            for (Command cmd : commands.values()) {
                System.out.printf("%11s - %s%n", cmd.getName(), cmd.getHelp());
                if (!Objects.equals(cmd.getParameterHelp(), "")) {
                    System.out.printf("%14s%s%n", "", cmd.getParameterHelp());
                }
            }
            result = false;
        } else {
            Command cmd = commands.get(str);
            if (cmd == null) {
                printRepl("Unknown command: " + str + ". Type \"help\" to get a list of available commands");
                result = false;
            } else {
                try {
                    cmd.execute(param == null ? "" : param);
                    result = true;
                } catch (Exception e) {
                    printRepl("Command " + str + " " + param + " caused an exception. Internal state may be inconsistent");
                    result = false;
                }
            }
        }

        float time = Duration.between(start, LocalTime.now()).toMillis() / 1000f;
        printRepl("Command executed in " + time + " seconds");
        return result;
    }

    private void initCommands() {
        // help
        commands.put("help", new Command(
                "help", this,
                (param) -> false,
                "Show available commands", false, ""
        ));

        // events: vis alt som finnes i listeners (nyttig for debugging)
        commands.put("events", new Command(
                "events", this,
                (param) -> {
                    if (listeners.isEmpty()) {
                        printRepl("No registered events.");
                    } else {
                        printRepl("Registered events:");
                        for (String k : listeners.keySet()) System.out.println("  " + k);
                    }
                    return true;
                },
                "List registered events (from reactions)", false, ""
        ));

        // message <id>  — støtter både keys "message:<id>" og bare "<id>"
        commands.put("message", new Command(
                "message", this,
                (param) -> {
                    String key = resolveMessageKey(param);
                    Runnable listener = key == null ? null : listeners.get(key);
                    if (listener != null) {
                        listener.run();
                    } else {
                        printRepl("No listener for message: " + param);
                    }
                    return true;
                },
                "Trigger a 'message [id]' reaction", true, "Usage: message <id>"
        ));

        // obstacle — prøver nøkkel "obstacle"
        commands.put("obstacle", new Command(
                "obstacle", this,
                (param) -> {
                    Runnable r = listeners.get("obstacle");
                    if (r != null) r.run();
                    else printRepl("No listener for 'obstacle'");
                    return true;
                },
                "Trigger an 'on obstacle' reaction", false, ""
        ));

        // lowbattery — prøver nøkkel "lowbattery"
        commands.put("lowbattery", new Command(
                "lowbattery", this,
                (param) -> {
                    Runnable r = listeners.get("lowbattery");
                    if (r != null) r.run();
                    else printRepl("No listener for 'lowbattery'");
                    return true;
                },
                "Trigger an 'on low battery' reaction", false, ""
        ));

        // info — print hele heapen
        commands.put("info", new Command(
                "info", this,
                (param) -> {
                    printRepl("Heap: " + heap);
                    if (initialExecution != null) {
                        printRepl("Initial execution: " + initialExecution.getId());
                    }
                    return true;
                },
                "Print heap info (position/altitude/battery/distance)", false, ""
        ));

        // exit — avslutt REPL
        commands.put("exit", new Command(
                "exit", this,
                (param) -> { terminate(); return true; },
                "Exit the REPL", false, ""
        ));
    }

    /** Finn nøkkel i listeners for en message-id. Støtter både "message:<id>" og "<id>". */
    private String resolveMessageKey(String id) {
        if (id == null || id.isEmpty()) return null;
        if (listeners.containsKey(id)) return id;
        String prefixed = "message:" + id;
        if (listeners.containsKey(prefixed)) return prefixed;
        return null;
        // Merk: hvis du konsekvent registrerer som "message:<id>", vil denne fortsatt fungere.
    }

    public void terminate() {
        System.out.println("Terminating the REPL");
        this.terminating = true;
    }
}*/
