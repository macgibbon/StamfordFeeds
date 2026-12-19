package feedcosts;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DefaultsLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void loadDefaultsCopiesFeedcostJsonToTargetDirectory() throws Exception {
        DefaultsLoader defaultsLoader = new DefaultsLoader(tempDir.toFile());

        defaultsLoader.loadDefaults();

        Path copiedDefaults = tempDir.resolve("feedcost.json");
        assertTrue(Files.exists(copiedDefaults));
        assertTrue(Files.size(copiedDefaults) > 0);
    }

    @Test
    void loadDefaultsDoesNotOverwriteExistingFile() throws Exception {
        Path copiedDefaults = tempDir.resolve("feedcost.json");
        Files.writeString(copiedDefaults, "sentinel-content");
        long beforeSize = Files.size(copiedDefaults);

        DefaultsLoader defaultsLoader = new DefaultsLoader(tempDir.toFile());
        defaultsLoader.loadDefaults();

        assertEquals("sentinel-content", Files.readString(copiedDefaults));
        assertEquals(beforeSize, Files.size(copiedDefaults));
    }
}
