package com.gerkovger.hephaestus.aconvert;

import java.util.List;

public record Result(
        String name,
        List<String> cmd,
        int exitCode,
        long durationMillis
)
{
    public boolean success() {
        return exitCode == 0;
    }
}
