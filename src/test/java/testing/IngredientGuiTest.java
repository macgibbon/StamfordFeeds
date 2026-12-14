package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.Ingredient;
import feedcosts.Model;
import javafx.event.EventHandler;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TableColumn.CellEditEvent;
import javafx.scene.control.TablePosition;

class IngredientGuiTest extends MainViewGuiTest {

    @Test
    void addIngredientAddsRowAndModelEntry() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        clickOn("Add Ingredient");

        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("Barley");
        clickOn(fields.get(1)).write("Barley Meal");
        clickOn(fields.get(2)).write("275");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before + 1, ingredientsTable.getItems().size());
        assertNotNull(Model.getInstance().ingredients.get("Barley"));
    }

    @Test
    void addIngredientWithInvalidPriceShowsWarningAndKeepsData() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        clickOn("Add Ingredient");

        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("Rye");
        clickOn(fields.get(1)).write("Rye Meal");
        clickOn(fields.get(2)).write("abc");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add ingredient").queryLabeled();
        lookup("Price / Ton must be a valid number.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, ingredientsTable.getItems().size());
        assertNull(Model.getInstance().ingredients.get("Rye"));
    }

    @Test
    void addIngredientWithMissingDescriptionShowsWarningAndKeepsData() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        clickOn("Add Ingredient");

        List<TextField> fields = dialogTextFields();
        clickOn(fields.get(0)).write("Rye");
        clickOn(fields.get(2)).write("250");
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("Could not add ingredient").queryLabeled();
        lookup("All fields are required.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, ingredientsTable.getItems().size());
        assertNull(Model.getInstance().ingredients.get("Rye"));
    }

    @Test
    void addIngredientCancelKeepsData() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        clickOn("Add Ingredient");
        clickOn("Cancel");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, ingredientsTable.getItems().size());
    }

    @Test
    void deleteIngredientRemovesSelectedRowAndModelEntry() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();
        Ingredient firstIngredient = ingredientsTable.getItems().get(0);

        clickOn(firstIngredient.ingredient());
        clickOn("Delete Ingredient");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before - 1, ingredientsTable.getItems().size());
        assertNull(Model.getInstance().ingredients.get(firstIngredient.ingredient()));
    }

    @Test
    void deleteIngredientWithoutSelectionShowsWarningAndKeepsData() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        interact(() -> ingredientsTable.getSelectionModel().clearSelection());
        WaitForAsyncUtils.waitForFxEvents();

        clickOn("Delete Ingredient");

        WaitForAsyncUtils.waitForFxEvents();
        lookup("No ingredient selected").queryLabeled();
        lookup("Select an ingredient to delete.").queryLabeled();
        clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, ingredientsTable.getItems().size());
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void editIngredientPriceUpdatesModel() {
        TableView<Ingredient> ingredientsTable = lookup("#ingredientstable").queryTableView();
        Ingredient firstIngredient = ingredientsTable.getItems().get(0);
        String ingredientName = firstIngredient.ingredient();

        interact(() -> {
            TableColumn priceColumn = ingredientsTable.getColumns().get(2);
            EventHandler<CellEditEvent<Ingredient, Object>> commitHandler = priceColumn.getOnEditCommit();
            CellEditEvent<Ingredient, Object> event = new CellEditEvent<>(
                    ingredientsTable,
                    new TablePosition<>(ingredientsTable, 0, priceColumn),
                    TableColumn.editCommitEvent(),
                    "987.5");
            commitHandler.handle(event);
        });
        WaitForAsyncUtils.waitForFxEvents();

        Ingredient updated = Model.getInstance().ingredients.get(ingredientName);
        assertNotNull(updated);
        assertTrue(Math.abs(updated.pricePerTon() - 987.5) < 0.0001);
    }
}
