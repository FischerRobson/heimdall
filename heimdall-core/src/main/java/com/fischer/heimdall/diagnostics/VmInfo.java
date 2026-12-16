package com.fischer.heimdall.diagnostics;

import com.fischer.heimdall.runtime.ConfigResource;

import java.util.ArrayList;
import java.util.List;

/**
 * How the JVM is set up: the flags in effect (set on the command line or chosen by the
 * JVM's ergonomics, from {@code VM.flags}), the garbage collectors and, when allowed, the
 * command-line arguments with secrets masked.
 */
public record VmInfo(String vmName, String vmVersion, List<Flag> flags, List<String> garbageCollectors,
                     int availableProcessors, long maxHeapBytes, List<String> inputArguments) {

    /** {@code -XX:MaxHeapSize=4294967296} → (MaxHeapSize, 4294967296); {@code -XX:+UseG1GC} → (UseG1GC, true). */
    public record Flag(String name, String value) {}

    static List<Flag> parseFlags(String output) {
        List<Flag> flags = new ArrayList<>();
        for (String token : output.trim().split("\\s+")) {
            if (!token.startsWith("-XX:")) continue;
            String flag = token.substring(4);
            if (flag.startsWith("+") || flag.startsWith("-")) {
                flags.add(new Flag(flag.substring(1), String.valueOf(flag.charAt(0) == '+')));
            } else {
                int eq = flag.indexOf('=');
                flags.add(eq < 0 ? new Flag(flag, "") : new Flag(flag.substring(0, eq), flag.substring(eq + 1)));
            }
        }
        flags.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        return flags;
    }

    /** {@code -Ddb.password=x} → {@code -Ddb.password=***}; credentials inside values are masked too. */
    static String maskArgument(String argument) {
        if (argument.startsWith("-D")) {
            int eq = argument.indexOf('=');
            if (eq > 2) {
                String name = argument.substring(2, eq);
                String value = argument.substring(eq + 1);
                return "-D" + name + "=" + (ConfigResource.isSecretName(name) ? "***" : ConfigResource.maskInline(value));
            }
        }
        return ConfigResource.maskInline(argument);
    }
}
