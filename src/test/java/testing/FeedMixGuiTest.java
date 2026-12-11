package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.FeedMix;
import feedcosts.Model;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableView;

class FeedMixGuiTest extends MainViewGuiTest {

    @Test
    void addFeedMixAddsTopLevelTreeRow() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        clickOn("Add Feed Mix");

        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("StarterMix");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before + 1, feedMixTable.getRoot().getChildren().size());
        assertNotNull(Model.getInstance().feedMixes.get("StarterMix"));
    }

    @Test
    void addFeedMixWithEmptyNameShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        clickOn("Add Feed Mix");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add feed mix").queryLabeled();
        lookup("Feed mix name is required.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedMixWithDuplicateNameShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        clickOn("Add Feed Mix");
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("lowDairyMix");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add feed mix").queryLabeled();
        lookup("Feed mix name already exists.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedIngredientAddsIngredientToSelectedMix() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");

        ComboBox<String> ingredientCombo = lookup(".dialog-pane .combo-box").queryComboBox();
        interact(() -> ingredientCombo.getSelectionModel().select("Canola"));
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("123");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before + 1, updatedMixNode.getChildren().size());
    }

    @Test
    void deleteFeedIngredientRemovesSelectedIngredientFromMix() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            TreeItem<FeedMix> ingredientNode = mixNode.getChildren().get(0);
            feedMixTable.getSelectionModel().select(ingredientNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Feed Ingredient");

        WaitForAsyncUtils.waitForFxEvents();

        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before - 1, updatedMixNode.getChildren().size());
    }

    @Test
    void deleteFeedIngredientWithoutIngredientSelectionShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Feed Ingredient");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Cannot delete ingredient").queryLabeled();
        lookup("Select a feed ingredient row to delete.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }

    @Test
    void addFeedIngredientWithoutFeedSelectionShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> feedMixTable.getSelectionModel().clearSelection());
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Cannot add ingredient").queryLabeled();
        lookup("Select a feed mix row first.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }
}
