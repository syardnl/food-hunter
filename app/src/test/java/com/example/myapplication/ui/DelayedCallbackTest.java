package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A view in a fragment's binding is detached before onDestroyView, and then removeCallbacks does
 * nothing. A timer started on such a view runs after the screen has closed and crashes. This
 * checks the source; the crash itself needs a phone (docs/test_log.md).
 */
public class DelayedCallbackTest {

    private static final Pattern TIMER_ON_VIEW =
            Pattern.compile("binding\\s*(\\.\\s*\\w+(\\(\\))?\\s*)+\\.\\s*postDelayed\\s*\\(");

    @Test
    public void noTimerIsStartedOnAViewOfTheBinding() throws IOException {
        List<Path> files;
        try (Stream<Path> all = Files.walk(Paths.get("src/main/java"))) {
            files = all.filter(file -> file.toString().endsWith(".java"))
                    .collect(Collectors.toList());
        }
        assertFalse(files.isEmpty());
        List<String> found = new ArrayList<>();
        for (Path file : files) {
            String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (TIMER_ON_VIEW.matcher(source).find()) {
                found.add(file.getFileName().toString());
            }
        }
        assertEquals(Collections.emptyList(), found);
    }
}
