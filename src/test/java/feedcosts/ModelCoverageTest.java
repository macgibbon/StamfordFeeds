package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModelCoverageTest {

    private Model model;

    @BeforeEach
    void setUp() {
        model = Model.getInstance();
        model.setFeedMixes(new TreeMap<>());
        model.setIngredients(new TreeMap<>());
        model.setDirty(false);
    }

    @Test
    void containsAndRemoveFeedMixUpdatesState() {
        FeedMix starter = new FeedMix("Starter", Map.of());

        model.putFeedMix(starter);
        assertTrue(model.containsFeedMix("Starter"));

        model.setDirty(false);
        model.removeFeedMix("Starter");

        assertFalse(model.containsFeedMix("Starter"));
        assertTrue(model.isDirty.get());
    }

    @Test
    void isIngredientUsedReturnsTrueWhenReferencedAndFalseOtherwise() {
        Ingredient corn = new Ingredient("Corn20", "Corn", 250.0);
        model.putIngredient(corn.name(), corn);

        FeedMix highDairy = new FeedMix("HighDairy", Map.of("Corn20", 1200.0));
        model.putFeedMix(highDairy);

        assertTrue(model.isIngredientUsed("Corn20"));
        assertFalse(model.isIngredientUsed("Soy"));
    }

    @Test
    void updateFeedIngredientAmountChangesStoredValue() {
        Ingredient canola = new Ingredient("Canola", "Canola Meal", 300.0);
        model.putIngredient(canola.name(), canola);

        FeedMix mix = new FeedMix("Lactation", new TreeMap<>(Map.of("Canola", 500.0)));
        model.putFeedMix(mix);
        model.setDirty(false);

        model.updateFeedIngredientAmount("Lactation", "Canola", 750.0);

        assertEquals(750.0, model.getFeedMixes().get("Lactation").getIngredients().get("Canola"));
        assertTrue(model.isDirty.get());
    }

    @Test
    void removeFeedIngredientDeletesEntryAndMarksDirty() {
        Ingredient barley = new Ingredient("Barley", "Barley Meal", 210.0);
        model.putIngredient(barley.name(), barley);

        FeedMix mix = new FeedMix("Grower", new TreeMap<>(Map.of("Barley", 400.0)));
        model.putFeedMix(mix);
        model.setDirty(false);

        model.removeFeedIngredient("Grower", "Barley");

        assertFalse(model.getFeedMixes().get("Grower").getIngredients().containsKey("Barley"));
        assertTrue(model.isDirty.get());
    }
}
