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
 //       assertNotNull(Model.getInstance().feedMixes.get("StarterMix"));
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
    void addFeedMixWithWhitespaceNameShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        clickOn("Add Feed Mix");
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("   ");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add feed mix").queryLabeled();
        lookup("Feed mix name is required.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedMixCancelKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        clickOn("Add Feed Mix");
        clickOn("Cancel");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void deleteFeedMixRemovesSelectedTopLevelRow() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        interact(() -> feedMixTable.getSelectionModel().select(feedMixTable.getRoot().getChildren().get(0)));
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Feed Mix");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before - 1, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void deleteFeedMixWithoutSelectionShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        int before = feedMixTable.getRoot().getChildren().size();

        interact(() -> feedMixTable.getSelectionModel().clearSelection());
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Feed Mix");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("No feed mix selected").queryLabeled();
        lookup("Select a feed mix row to delete.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void deleteFeedMixWithIngredientSelectionShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = feedMixTable.getRoot().getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode.getChildren().get(0));
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Feed Mix");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("No feed mix selected").queryLabeled();
        lookup("Select a feed mix row to delete.").queryLabeled();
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

        ComboBox<?> ingredientCombo = lookup(".dialog-pane .combo-box").queryComboBox();
        interact(() -> ingredientCombo.getSelectionModel().selectFirst());
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("123");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before + 1, updatedMixNode.getChildren().size());
    }

    @Test
    void addFeedIngredientCancelKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");
        clickOn("Cancel");

        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }

    @Test
    void addFeedIngredientWithZeroAmountShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("0");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add feed ingredient").queryLabeled();
        lookup("Amount must be greater than zero.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }

    @Test
    void addFeedIngredientWithoutIngredientSelectionShowsWarningAndKeepsData() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        interact(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");
        ComboBox<?> ingredientCombo = lookup(".dialog-pane .combo-box").queryComboBox();
        interact(() -> ingredientCombo.getSelectionModel().clearSelection());
        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("125");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add feed ingredient").queryLabeled();
        lookup("Choose an ingredient.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }

    @Test
    void addFeedIngredientWhenIngredientListEmptyShowsWarning() {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable();
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        interact(() -> {
            feedMixTable.getSelectionModel().select(mixNode);
            Model.getInstance().clearIngredients();
        });
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Add Feed Ingredient");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Cannot add ingredient").queryLabeled();
        lookup("No ingredients available. Add ingredients first.").queryLabeled();
        clickOn("OK");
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
