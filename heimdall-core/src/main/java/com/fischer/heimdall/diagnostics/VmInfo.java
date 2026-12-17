package com.fischer.heimdall.diagnostics;

import com.fischer.heimdall.runtime.ConfigResource;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class VmInfo {
    private final String vmName;
    private final String vmVersion;
    private final List<Flag> flags;
    private final List<String> garbageCollectors;
    private final int availableProcessors;
    private final long maxHeapBytes;
    private final List<String> inputArguments;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Flag {
        private final String name;
        private final String value;
    }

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
        flags.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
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
