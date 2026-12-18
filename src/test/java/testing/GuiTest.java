
package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.util.WaitForAsyncUtils.asyncFx;
import static org.testfx.util.WaitForAsyncUtils.waitFor;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.FeedMix;
import feedcosts.Ingredient;
import feedcosts.MainApp;
import feedcosts.Model;
import javafx.event.EventHandler;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.TableColumn.CellEditEvent;
import javafx.stage.Stage;

@ExtendWith(ApplicationExtension.class)
public class GuiTest extends MainApp {

    Model model;

    @Start
    public void onStart(Stage primaryStage) throws Exception {
        super.start(primaryStage);
 
    }
    
    @Test
    void addIngredientAddsRowAndModelEntry(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        robot.clickOn("Add Ingredient");

        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("Barley");
        robot.clickOn(fields.get(1)).write("Barley Meal");
        robot.clickOn(fields.get(2)).write("275");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before + 1, ingredientsTable.getItems().size());
        assertNotNull(Model.getInstance().getIngredient("Barley"));
        
       // ingredientsTable = lookup("#ingredientstable").queryTableView();
        before = ingredientsTable.getItems().size();
        Ingredient firstIngredient = ingredientsTable.getItems().get(0);

        robot.clickOn("Barley");
        robot.clickOn("Delete Ingredient");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before - 1, ingredientsTable.getItems().size());
        assertNull(Model.getInstance().getIngredient(firstIngredient.name()));
    }

    
    @Test
    void addIngredientCancelKeepsData(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        robot.clickOn("Add Ingredient");
        robot.clickOn("Cancel");

        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, ingredientsTable.getItems().size());
    }
    
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void editIngredientPriceUpdatesModel(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        Ingredient firstIngredient = ingredientsTable.getItems().get(0);
        String ingredientName = firstIngredient.name();
        
        waitFor(asyncFx(() -> {
            TableColumn priceColumn = ingredientsTable.getColumns().get(2);
            EventHandler<CellEditEvent<Ingredient, Double>> commitHandler = priceColumn.getOnEditCommit();
            CellEditEvent<Ingredient, Double> event = new CellEditEvent<>(
                    ingredientsTable,
                    new TablePosition<>(ingredientsTable, 0, priceColumn),
                    TableColumn.editCommitEvent(),
                    987.5);
            commitHandler.handle(event);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();

        WaitForAsyncUtils.waitForFxEvents();

        Ingredient updated = Model.getInstance().getIngredient(ingredientName);
        assertNotNull(updated);
        assertTrue(Math.abs(updated.pricePerTon() - 987.5) < 0.0001);
    }
  
    
    @Test
    void addFeedMixAddsTopLevelTreeRow(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        int before = feedMixTable.getRoot().getChildren().size();
        robot.clickOn("HighDairyMix");
        robot.clickOn("Add Feed Mix");

        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("StarterMix");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before + 1, feedMixTable.getRoot().getChildren().size());
        assertNotNull(Model.getInstance().getFeedMixes().get("StarterMix"));
        
        
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        before = mixNode.getChildren().size();

        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
            TreeItem<FeedMix> ingredientNode = mixNode.getChildren().get(0);
            feedMixTable.getSelectionModel().select(ingredientNode);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();

        robot.clickOn("StarterMix");

        robot.clickOn("Delete Feed Mix");

        WaitForAsyncUtils.waitForFxEvents();

        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, updatedMixNode.getChildren().size());
    }
    @Test
    void addFeedIngredientAddsIngredientToSelectedMix(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();

        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();
        

        robot.clickOn("Add Feed Ingredient");

        ComboBox<?> ingredientCombo = robot.lookup(".dialog-pane .combo-box").queryComboBox();
        waitFor(asyncFx(() -> ingredientCombo.getSelectionModel().selectFirst()));
        waitForFxEvents();
        List<TextField> fields = dialogTextFields(robot);

        robot.clickOn(fields.get(0)).write("100");

        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        
        
        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before + 1, updatedMixNode.getChildren().size());
        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
      //      feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("Canola");

 
        robot.clickOn("Delete Feed Ingredient");
        WaitForAsyncUtils.waitForFxEvents();
        assertEquals(before, updatedMixNode.getChildren().size()); 
    }
    
    protected List<TextField> dialogTextFields(FxRobot robot) {
        WaitForAsyncUtils.waitForFxEvents();
        List<TextField> fields = new ArrayList<>(robot.lookup(".dialog-pane .text-field").queryAllAs(TextField.class));
        fields.sort(Comparator.comparingDouble(TextField::getLayoutY));
        return fields;
    }
    
    protected TreeTableView<FeedMix> selectFeedMixTabAndGetTable(FxRobot robot) {
        TabPane tabPane = robot.lookup("#tabpane").query();
        waitFor(asyncFx(() -> tabPane.getSelectionModel().select(1)));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();
        return robot.lookup("#feedmixtable").query();
    }
    
   
    

   
}