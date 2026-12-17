package com.fischer.heimdall.diagnostics;

import com.fischer.heimdall.runtime.ConfigResource;

import java.util.ArrayList;
import java.util.List;

public record VmInfo(String vmName, String vmVersion, List<Flag> flags, List<String> garbageCollectors,
                     int availableProcessors, long maxHeapBytes, List<String> inputArguments) {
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
