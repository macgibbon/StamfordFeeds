package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.Ingredient;
import feedcosts.Model;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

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
}
