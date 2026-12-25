package feedcosts;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.application.Platform;
import javafx.stage.Stage;

@ExtendWith(ApplicationExtension.class)
class ErrorCatcherTest {

    @Start
    void start(Stage stage) {
        stage.show();
    }

    @Test
    void configureLoggerSuccessPath() throws IOException {
        Logger testLogger = Logger.getLogger("feedcosts.ErrorCatcherTest.success." + System.nanoTime());
        File tempDir = Files.createTempDirectory("errorcatcher-logs").toFile();

        boolean configured = ErrorCatcher.configureLogger(testLogger, tempDir, LocalDateTime.of(2026, 12, 24, 0, 0), FileHandler::new);

        assertTrue(configured);
        assertFalse(testLogger.getUseParentHandlers());

        for (Handler handler : testLogger.getHandlers()) {
            handler.close();
            testLogger.removeHandler(handler);
        }
    }

    @Test
    void configureLoggerFailurePath() {
        Logger testLogger = Logger.getLogger("feedcosts.ErrorCatcherTest.failure." + System.nanoTime());

        boolean configured = ErrorCatcher.configureLogger(
                testLogger,
                new File("unused"),
                LocalDateTime.of(2026, 12, 24, 0, 0),
                (pattern, limit, count, append) -> {
                    throw new IOException("Expected test failure");
                });

        assertFalse(configured);
        
        ErrorCatcher emptyObject = new ErrorCatcher();
    }

  
}