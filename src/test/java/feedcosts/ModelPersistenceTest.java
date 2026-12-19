package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModelPersistenceTest {

    private static final Path MODEL_FILE = Path.of(System.getProperty("user.home"), ".feedcosts", "feedcost.json");

    private byte[] originalFileBytes;
    private boolean fileOriginallyExisted;

    @BeforeEach
    void backupExistingModelFile() throws IOException {
        fileOriginallyExisted = Files.exists(MODEL_FILE);
        if (fileOriginallyExisted) {
            originalFileBytes = Files.readAllBytes(MODEL_FILE);
        }
    }

    @AfterEach
    void restoreModelFile() throws IOException {
        if (fileOriginallyExisted) {
            Files.createDirectories(MODEL_FILE.getParent());
            Files.write(MODEL_FILE, originalFileBytes);
        } else {
            Files.deleteIfExists(MODEL_FILE);
        }
    }

    @Test
    void saveWritesJsonAndClearsDirtyFlag() throws IOException {
        Model model = Model.getInstance();
        model.setFeedMixes(new TreeMap<>());
        model.setIngredients(new TreeMap<>());

        Ingredient corn = new Ingredient("Corn20", "Ground Corn", 275.0);
        model.putIngredient(corn.name(), corn);
        model.putFeedMix(new FeedMix("PersistMix", new TreeMap<>(Map.of("Corn20", 500.0))));

        model.save();

        assertTrue(Files.exists(MODEL_FILE));
        String json = Files.readString(MODEL_FILE);
        assertTrue(json.contains("PersistMix"));
        assertFalse(model.isDirty.get());
    }

    @Test
    void loadFromDiskReadsSavedData() throws IOException {
        Model model = Model.getInstance();
        model.setFeedMixes(new TreeMap<>());
        model.setIngredients(new TreeMap<>());

        Ingredient canola = new Ingredient("Canola", "Canola Meal", 300.0);
        model.putIngredient(canola.name(), canola);
        model.putFeedMix(new FeedMix("LoadedMix", new TreeMap<>(Map.of("Canola", 750.0))));
        model.save();

        Model loaded = Model.loadFromDisk();

        assertTrue(loaded.containsFeedMix("LoadedMix"));
        assertEquals(750.0, loaded.getFeedMixes().get("LoadedMix").getIngredients().get("Canola"));
        assertEquals(300.0, loaded.getPriceTon("Canola"));
    }
}
