package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ErrorUtilitiesTest {

    @TempDir
    Path tempDir;

    @Test
    void getCauseReturnsDeepestCause() {
        Throwable root = new IllegalArgumentException("root cause");
        Throwable middle = new RuntimeException("middle", root);
        Throwable top = new Exception("top", middle);

        Throwable result = ErrorDisplay.getCause(top);

        assertEquals(root, result);
    }

    @Test
    void printCrashLogWritesStartupCrashLog() throws Exception {
        setAppDir(tempDir.toFile());
        Throwable crash = new IllegalStateException("boom");

        ErrorCatcher.printCrashLog(crash);

        Path logPath = tempDir.resolve("StartupCrash.log");
        assertTrue(Files.exists(logPath));
        String contents = Files.readString(logPath);
        assertTrue(contents.contains("IllegalStateException"));
        assertTrue(contents.contains("boom"));
    }

    private static void setAppDir(File appDir) throws Exception {
        Field appDirField = ErrorCatcher.class.getDeclaredField("appDir");
        appDirField.setAccessible(true);
        appDirField.set(null, appDir);
    }
}
