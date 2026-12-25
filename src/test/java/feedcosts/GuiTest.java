
package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.testfx.util.WaitForAsyncUtils.asyncFx;
import static org.testfx.util.WaitForAsyncUtils.waitFor;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

@ExtendWith(ApplicationExtension.class)
public class GuiTest extends MainApp {

    Model model;
   Stage stage;

    @Start
    public void onStart(Stage primaryStage) throws Exception {
        super.start(primaryStage);
        this.stage = primaryStage;
    }

    @Test
    void printButtonAndFeedSheetPdf(FxRobot robot, @TempDir Path tempDir) throws Exception {
        TabPane tabPane = robot.lookup("#tabpane").query();
        assertEquals("Ingredients", tabPane.getSelectionModel().getSelectedItem().getText());
        assertEquals("Print", robot.lookup("#btnprint").queryButton().getText());
        robot.clickOn("Feed Mixes");
        Button feedMixPrint = robot.lookup("#btnprint2").queryButton();
        assertEquals("Print", feedMixPrint.getText());
        assertTrue(feedMixPrint.isVisible());
        assertFalse(feedMixPrint.isDisabled());
        assertNotNull(feedMixPrint.getOnAction());
        robot.clickOn("Ingredients");

        Path populated = tempDir.resolve("ingredients.pdf");
        Path collapsed = tempDir.resolve("collapsed.pdf");
        Path empty = tempDir.resolve("empty.pdf");
        waitFor(asyncFx(() -> {
            TableView<Ingredient> ingredients = robot.lookup("#ingredientstable").queryTableView();
            TreeTableView<MyTreeNode> mixes = new TreeTableView<>();
            TreeTableColumn<MyTreeNode, String> nameColumn = new TreeTableColumn<>("Feed Mix Name");
            nameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMix mix
                    ? mix.getFeedMixName() : ""));
            TreeTableColumn<MyTreeNode, String> costColumn = new TreeTableColumn<>("Feed Mix Cost");
            costColumn.setCellValueFactory(data -> new SimpleStringProperty(
                    data.getValue().getValue() instanceof FeedMix mix ? (mix.getFeedMixName().equals("Layer Mix") ? "123.45" : "0.00") : ""));
            mixes.getColumns().add(costColumn);
            mixes.getColumns().add(nameColumn);
            TreeTableColumn<MyTreeNode, String> ingredientColumn = new TreeTableColumn<>("Ingredient Name");
            ingredientColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMixComponent component
                    ? component.name() : ""));
            TreeTableColumn<MyTreeNode, String> amountColumn = new TreeTableColumn<>("Ingredient Amount");
            amountColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMixComponent ? "10.00" : ""));
            TreeTableColumn<MyTreeNode, String> ingredientCostColumn = new TreeTableColumn<>("Ingredient Cost");
            ingredientCostColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMixComponent ? "23.45" : ""));
            mixes.getColumns().addAll(ingredientColumn, amountColumn, ingredientCostColumn);
            TreeItem<MyTreeNode> root = new TreeItem<>();
            TreeItem<MyTreeNode> mix = new TreeItem<>(new FeedMix("Layer Mix", Map.of()));
            mix.getChildren().add(new TreeItem<>(new FeedMixComponent("Layer Mix", "Hidden component", "Hidden", 10.0)));
            mix.setExpanded(true);
            root.getChildren().add(mix);
            root.getChildren().add(new TreeItem<>(new FeedMix("Empty Mix", Map.of())));
            mixes.setRoot(root);
            TableView<Ingredient> testTable = new TableView<>();
            testTable.getColumns().addAll(ingredients.getColumns().stream()
                    .map(column -> new javafx.scene.control.TableColumn<Ingredient, Object>(column.getText())).toList());
            testTable.getItems().addAll(new Ingredient("Corn", "Corn meal", 100.0),
                    new Ingredient("Oats", "Oat meal", 200.0));
            try {
                new FeedSheet().write(populated.toFile(), testTable, mixes);
                assertTrue(mix.isExpanded());
                mix.setExpanded(false);
                new FeedSheet().write(collapsed.toFile(), testTable, mixes);
                assertFalse(mix.isExpanded());
                testTable.getItems().clear();
                root.getChildren().clear();
                new FeedSheet().write(empty.toFile(), testTable, mixes);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }));

        PdfPrintTest.FakePrinterJob printJob = new PdfPrintTest.FakePrinterJob();
     //   MainController.printPdf(populated.toFile(), printJob);
        assertEquals(3, printJob.pageCountAtPrint);

        PdfReader reader = new PdfReader(Files.readAllBytes(populated));
        try {
            assertEquals(3, reader.getNumberOfPages());
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(text.contains("Ingredient"));
            assertTrue(text.contains("Description"));
            assertTrue(text.contains("Price / Ton"));
            assertTrue(text.contains("Corn") && text.contains("Corn meal") && text.contains("$100.00"));
            assertTrue(text.contains("Oats") && text.contains("Oat meal") && text.contains("$200.00"));
            String mixText = new PdfTextExtractor(reader).getTextFromPage(2);
            assertTrue(mixText.contains("Feed Mixes"));
            assertTrue(mixText.contains("Feed Mix Name") && mixText.contains("Feed Mix Cost"));
            assertTrue(mixText.contains("Layer Mix") && mixText.contains("123.45"));
            assertTrue(mixText.contains("Empty Mix") && mixText.contains("0.00"));
            assertFalse(mixText.contains("Hidden component"));
            String details = new PdfTextExtractor(reader).getTextFromPage(3);
            assertTrue(details.contains("Feed Mix Details"));
            assertTrue(details.contains("Layer Mix") && details.contains("123.45"));
            assertTrue(details.contains("Hidden component") && details.contains("10.00") && details.contains("23.45"));
            assertTrue(details.contains("Empty Mix"));
            assertTrue(details.indexOf("Layer Mix") < details.indexOf("Hidden component"));
            assertTrue(details.indexOf("Hidden component") < details.indexOf("Empty Mix"));
            PdfReader collapsedReader = new PdfReader(Files.readAllBytes(collapsed));
            try {
                assertEquals(mixText, new PdfTextExtractor(collapsedReader).getTextFromPage(2));
                assertEquals(details, new PdfTextExtractor(collapsedReader).getTextFromPage(3));
            } finally {
                collapsedReader.close();
            }
        } finally {
            reader.close();
        }
        PdfReader emptyReader = new PdfReader(Files.readAllBytes(empty));
        try {
            assertEquals(3, emptyReader.getNumberOfPages());
            assertTrue(new PdfTextExtractor(emptyReader).getTextFromPage(1).contains("Ingredients"));
            String emptyMixText = new PdfTextExtractor(emptyReader).getTextFromPage(2);
            assertTrue(emptyMixText.contains("Feed Mix Name") && emptyMixText.contains("Feed Mix Cost"));
            assertFalse(emptyMixText.contains("Layer Mix"));
            assertTrue(new PdfTextExtractor(emptyReader).getTextFromPage(3).contains("Feed Mix Details"));
        } finally {
            emptyReader.close();
        }
    }

    @Test
    void feedMixTablesStayTogetherWhenTheyFit(FxRobot robot, @TempDir Path tempDir) throws Exception {
        Path pdf = tempDir.resolve("pagination.pdf");
        waitFor(asyncFx(() -> {
            TableView<Ingredient> ingredients = new TableView<>();
            ingredients.getColumns().addAll(robot.lookup("#ingredientstable").<TableView<Ingredient>>query().getColumns().stream()
                    .map(column -> new javafx.scene.control.TableColumn<Ingredient, Object>(column.getText())).toList());

            TreeTableView<MyTreeNode> mixes = new TreeTableView<>();
            TreeTableColumn<MyTreeNode, String> name = new TreeTableColumn<>("Feed Mix Name");
            name.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMix mix
                    ? mix.getFeedMixName() : ""));
            TreeTableColumn<MyTreeNode, String> cost = new TreeTableColumn<>("Feed Mix Cost");
            cost.setCellValueFactory(data -> new SimpleStringProperty("0.00"));
            TreeTableColumn<MyTreeNode, String> component = new TreeTableColumn<>("Ingredient Name");
            component.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getValue() instanceof FeedMixComponent item
                    ? item.name() : ""));
            mixes.getColumns().add(name);
            mixes.getColumns().add(cost);
            mixes.getColumns().add(component);
            TreeItem<MyTreeNode> root = new TreeItem<>();
            for (String prefix : List.of("A", "B", "C")) {
                TreeItem<MyTreeNode> mix = new TreeItem<>(new FeedMix("Mix " + prefix, Map.of()));
                int count = prefix.equals("C") ? 100 : 32;
                for (int i = 0; i < count; i++) {
                    String itemName = String.format("%srow%03d", prefix, i);
                    mix.getChildren().add(new TreeItem<>(new FeedMixComponent("Mix " + prefix, itemName, "", 1.0)));
                }
                root.getChildren().add(mix);
            }
            mixes.setRoot(root);
            try {
                new FeedSheet().write(pdf.toFile(), ingredients, mixes);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }));

        PdfReader reader = new PdfReader(Files.readAllBytes(pdf));
        try {
            List<String> pages = new ArrayList<>();
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 3; page <= reader.getNumberOfPages(); page++) {
                pages.add(extractor.getTextFromPage(page));
            }
            int firstA = pageContaining(pages, "Arow000");
            int lastA = pageContaining(pages, "Arow031");
            int firstB = pageContaining(pages, "Brow000");
            int lastB = pageContaining(pages, "Brow031");
            int firstC = pageContaining(pages, "Crow000");
            int lastC = pageContaining(pages, "Crow099");
            assertTrue(firstA >= 0 && firstB >= 0 && firstC >= 0 && lastC >= 0);
            assertEquals(firstA, lastA);
            assertEquals(firstB, lastB);
            assertTrue(firstB > firstA);
            assertTrue(lastC > firstC);
            String allDetails = String.join("\n", pages);
            for (String prefix : List.of("A", "B", "C")) {
                int count = prefix.equals("C") ? 100 : 32;
                for (int i = 0; i < count; i++) {
                    assertTrue(allDetails.contains(String.format("%srow%03d", prefix, i)));
                }
            }
        } finally {
            reader.close();
        }
    }

    private static int pageContaining(List<String> pages, String text) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).contains(text)) {
                return i;
            }
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    @Test
    void feedSheetUsesLiveFeedMixCosts(FxRobot robot, @TempDir Path tempDir) throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ingredientName = "PDF ingredient " + suffix;
        String mixName = "PDF mix " + suffix;
        Path pdf = tempDir.resolve("live.pdf");
        waitFor(asyncFx(() -> {
            Model currentModel = Model.getInstance();
            boolean wasDirty = currentModel.isDirty.get();
            try {
                currentModel.putIngredient(ingredientName, new Ingredient(ingredientName, "PDF test", 300.0));
                currentModel.putFeedMix(new FeedMix(mixName, Map.of(ingredientName, 1000.0)));
                TreeTableView<MyTreeNode> mixes = (TreeTableView<MyTreeNode>) Util.reflectiveGetField(controller, "feedmixtable");
                TreeItem<MyTreeNode> mix = mixes.getRoot().getChildren().stream()
                        .filter(item -> ((FeedMix) item.getValue()).getFeedMixName().equals(mixName)).findFirst().orElseThrow();
                mix.setExpanded(true);
                TableView<Ingredient> ingredients = new TableView<>();
                ingredients.getColumns().addAll(robot.lookup("#ingredientstable").<TableView<Ingredient>>query().getColumns().stream()
                        .map(column -> new javafx.scene.control.TableColumn<Ingredient, Object>(column.getText())).toList());
                new FeedSheet().write(pdf.toFile(), ingredients, mixes);
                assertTrue(mix.isExpanded());
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                currentModel.removeFeedMix(mixName);
                currentModel.removeIngredient(ingredientName);
                currentModel.setDirty(wasDirty);
            }
        }));

        PdfReader reader = new PdfReader(Files.readAllBytes(pdf));
        try {
            String text = new PdfTextExtractor(reader).getTextFromPage(2);
            assertTrue(text.contains(mixName));
            assertTrue(text.contains("150.00"));
            assertFalse(text.contains(ingredientName));
            StringBuilder details = new StringBuilder();
            for (int page = 3; page <= reader.getNumberOfPages(); page++) {
                details.append(new PdfTextExtractor(reader).getTextFromPage(page)).append('\n');
            }
            assertTrue(details.toString().contains(mixName));
            assertTrue(details.toString().contains(ingredientName));
            assertTrue(details.toString().contains("PDF test"));
            assertTrue(details.toString().contains("1000.00"));
            assertTrue(details.toString().contains("150.00"));
        } finally {
            reader.close();
        }
    }

    @Test
    void forceErrorDisplayOnNullPointerException(FxRobot robot) {
        robot.clickOn("Feed Mixes");
        Method method = Util.reflectiveGetMethod(controller, "onDeleteFeedMix");        
        Platform.runLater(() -> {
            try {
                method.invoke(controller);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        Util.delay(1);
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("OK");
    }

    @Test
    void addAndDeleteIngredient(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();
        robot.clickOn("Add Ingredient");
        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("Barley");
        robot.clickOn(fields.get(1)).write("Barley Meal");
        robot.clickOn(fields.get(2)).write("275");
        robot.clickOn("OK");
        WaitForAsyncUtils.waitForFxEvents();
        Button saveButton = robot.lookup("#btnsave1").queryButton();
        assertFalse(saveButton.isDisabled());
        assertEquals(before + 1, ingredientsTable.getItems().size());
        assertNotNull(Model.getInstance().getIngredient("Barley"));

        // ingredientsTable = lookup("#ingredientstable").queryTableView();
        before = ingredientsTable.getItems().size();

        robot.clickOn("Barley");
        robot.clickOn("Delete Ingredient");
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn(saveButton);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(saveButton.isDisabled());
        assertEquals(before - 1, ingredientsTable.getItems().size());
    }
    
    @Test
    void deleteIngredientAlreadyUsed(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();
        robot.clickOn("CALCIUM");
        robot.clickOn("Delete Ingredient");
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("OK");
        WaitForAsyncUtils.waitForFxEvents();
        assertNotNull(Model.getInstance().getIngredient("CALCIUM"));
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
        robot.clickOn("Ingredients");
        robot.clickOn("344.00");
        robot.doubleClickOn("344.00");
        waitForFxEvents();
        robot.write("345.00");
        robot.type(javafx.scene.input.KeyCode.ENTER);
        waitForFxEvents();
        Ingredient[] ingredients = Model.getInstance().getIngredients().values().toArray(new Ingredient[0]);
        double updatedPrice = ingredients[1].pricePerTon();
        
        assertTrue(Math.abs(updatedPrice - 345) < 0.0001);
        robot.clickOn("1.00");
        robot.clickOn("345.00");
        robot.doubleClickOn("345.00");
        waitForFxEvents();
        robot.write("344.00");
        robot.type(javafx.scene.input.KeyCode.ENTER);
        waitForFxEvents();
        ingredients = Model.getInstance().getIngredients().values().toArray(new Ingredient[0]);
        double restoredPrice = ingredients[1].pricePerTon();
        assertTrue(Math.abs(restoredPrice - 344) < 0.0001);
    }

    @Test
    void addAndDeletedFeedMix(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        int before = feedMixTable.getRoot().getChildren().size();

        robot.clickOn("Add Feed Mix");

        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("StarterMix");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before + 1, feedMixTable.getRoot().getChildren().size());
        assertNotNull(Model.getInstance().getFeedMixes().get("StarterMix"));

        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        before = mixNode.getChildren().size();



        robot.clickOn("StarterMix");

        robot.clickOn("Delete Feed Mix");

        WaitForAsyncUtils.waitForFxEvents();


    }

    @Test
    void addIngredientToFeedMixNoAmount(FxRobot robot) {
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

        robot.clickOn("OK");
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("OK");
        List<TextField> fields = dialogTextFields(robot);

        robot.clickOn(fields.get(0)).write("100");

        robot.clickOn("OK");


    }

    @Test
    void addAndDeleteIngredientToFeedMix(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);
        int before = mixNode.getChildren().size();
        String mixName = mixNode.getValue().getFeedMixName();

        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();

        robot.clickOn("Add Feed Ingredient");

        ComboBox<Ingredient> ingredientCombo = robot.lookup(".dialog-pane .combo-box").queryComboBox();
        waitFor(asyncFx(() -> ingredientCombo.getSelectionModel().select(2)));
        String ingredientName = ingredientCombo.getSelectionModel().getSelectedItem().name();
        waitForFxEvents();
        List<TextField> fields = dialogTextFields(robot);

        robot.clickOn(fields.get(0)).write("100");

        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        TreeItem<FeedMix> updatedMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before + 1, updatedMixNode.getChildren().size());
        waitFor(asyncFx(() -> {
            updatedMixNode.setExpanded(true);
            // feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();
        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn(ingredientName);

        robot.clickOn("Delete Feed Ingredient");
        WaitForAsyncUtils.waitForFxEvents();
        TreeItem<FeedMix> afterDeletionMixNode = feedMixTable.getRoot().getChildren().get(0);
        assertEquals(before, afterDeletionMixNode.getChildren().size());
    }

    @Test
    void editFeedMixAmount(FxRobot robot) {
        robot.clickOn("Feed Mixes");
        robot.clickOn("Stamford Egg Layer");
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getSelectionModel().getSelectedItem();
        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
        }));
        waitForFxEvents();
        robot.doubleClickOn("80.00");
        robot.write("81.00");
        robot.type(javafx.scene.input.KeyCode.ENTER);
        waitForFxEvents();

        double amount = Model.getInstance().getFeedMixes().get("Stamford Egg Layer").getIngredients().get("Oyster Shells")
                .doubleValue();
        assertTrue(Math.abs(amount - 81) < 0.0001);
    }

    @Test
    void editFeedMixAmountWithNotNumber(FxRobot robot) {
        robot.clickOn("Feed Mixes");
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(2);
        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
        }));
        waitForFxEvents();
        robot.doubleClickOn("1410.00");
        robot.write("xxx");
        robot.type(javafx.scene.input.KeyCode.ENTER);

        waitForFxEvents();

        double amount = Model.getInstance().getFeedMixes().get("HOG GROWER 18% BULK").getIngredients().get("CORN").doubleValue();
        assertTrue(Math.abs(amount - 1410.00) < 0.0001);
    }

    @Test
    void addFeedIngredientWithZeroAmountDoesNotModifyFeedMix(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);

        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();

        int before = mixNode.getChildren().size();

        robot.clickOn("Add Feed Ingredient");
        ComboBox<?> ingredientCombo = robot.lookup(".dialog-pane .combo-box").queryComboBox();
        waitFor(asyncFx(() -> ingredientCombo.getSelectionModel().selectFirst()));
        waitForFxEvents();

        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("0");
        robot.clickOn("OK");
        robot.clickOn("OK");
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before, mixNode.getChildren().size());
    }

    @Test
    void addIngredientWithEmptyNameDoesNotAddRow(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        robot.clickOn("Add Ingredient");
        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(1)).write("Missing Name");
        robot.clickOn(fields.get(2)).write("250");
        robot.clickOn("OK");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before, ingredientsTable.getItems().size());
    }

    @Test
    void addIngredientWithNonNumericPriceDoesNotAddRow(FxRobot robot) {
        TableView<Ingredient> ingredientsTable = robot.lookup("#ingredientstable").queryTableView();
        int before = ingredientsTable.getItems().size();

        robot.clickOn("Add Ingredient");
        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("Bad Ingredient");
        robot.clickOn(fields.get(1)).write("Bad Description");
        robot.clickOn(fields.get(2)).write("Bad Price");
        robot.clickOn("OK");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before, ingredientsTable.getItems().size());
    }

    @Test
    void addFeedMixWithEmptyNameDoesNotAddRow(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        int before = feedMixTable.getRoot().getChildren().size();

        robot.clickOn("Add Feed Mix");
        robot.clickOn("OK");
        robot.clickOn("OK");
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedMixButCancel(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        int before = feedMixTable.getRoot().getChildren().size();

        robot.clickOn("Add Feed Mix");
        robot.clickOn("Cancel");
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedMixWithDuplicateNameDoesNotAddRow(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        int before = feedMixTable.getRoot().getChildren().size();
        String firstMixName = feedMixTable.getRoot().getChildren().get(0).getValue().getFeedMixName();

        robot.clickOn("Add Feed Mix");
        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write(firstMixName);
        robot.clickOn("OK");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("Cancel");

        assertEquals(before, feedMixTable.getRoot().getChildren().size());
    }

    @Test
    void addFeedIngredientWithNonNumericAmountDoesNotModifyFeedMix(FxRobot robot) {
        TreeTableView<FeedMix> feedMixTable = selectFeedMixTabAndGetTable(robot);
        TreeItem<FeedMix> mixNode = feedMixTable.getRoot().getChildren().get(0);

        waitFor(asyncFx(() -> {
            mixNode.setExpanded(true);
            feedMixTable.getSelectionModel().select(mixNode);
        }));
        waitForFxEvents();

        int before = mixNode.getChildren().size();

        robot.clickOn("Add Feed Ingredient");
        waitForFxEvents();
        ComboBox<?> ingredientCombo = robot.lookup(".dialog-pane .combo-box").queryComboBox();
        waitFor(asyncFx(() -> ingredientCombo.getSelectionModel().selectFirst()));
        waitForFxEvents();

        List<TextField> fields = dialogTextFields(robot);
        robot.clickOn(fields.get(0)).write("abc");
        robot.clickOn("OK");
        robot.clickOn("OK");

        WaitForAsyncUtils.waitForFxEvents();
        robot.clickOn("Cancel");

        assertEquals(before, mixNode.getChildren().size());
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

    @Test
    void testErrorDisplayGetCause(FxRobot robot) {
        IllegalArgumentException initialException = new IllegalArgumentException("Deliberate Test Error");
        Throwable error = new RuntimeException("Top level error", initialException);
        Throwable cause = ErrorCatcher.getCause(error);
        assertTrue(cause instanceof IllegalArgumentException);
        assertEquals("Deliberate Test Error", cause.getMessage());

        Throwable cause2 = ErrorCatcher.getCause(initialException);
        assertTrue(cause2 instanceof IllegalArgumentException);
        assertEquals("Deliberate Test Error", cause2.getMessage());
    }

    @Test
    void testFeedMixComponenttoString(FxRobot robot) {
        FeedMixComponent fmc = new FeedMixComponent("TMix", "Corn", "Corn meal 19%", 100.0);
        String actual = fmc.toString();
        String expected = "100.0 lbs of Corn(Corn meal 19%)";
        assertEquals(expected, actual);
    }

    @Test
    void testConstructors(FxRobot robot) {
        Alerts alerts = new Alerts();
        assertNotNull(alerts);        
        Model model = Model.getInstance();
        Exception e = null;
        try {
           model.getIngredient("notThere");
        } catch (Exception ex) {
           e = ex;
        }
        assertTrue(e.getMessage().contains("Ingredient not found"));
    }
    
    @Test
    void testExpandFeedMixIfNoSelection(FxRobot robot) {
        try {
            Util.reflectiveGetMethod(controller, "selectAndExpandFeedMix").invoke(controller, "sawdust");
        } catch (IllegalAccessException e) {
           fail("IllegalAccessException: " + e.getMessage());
        } catch (InvocationTargetException e) {
           fail("InvocationTargetException: " + e.getMessage());
        }
        Platform.runLater(() -> {
            stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
        });
    }
    
    
    
    void testBadLoadModel(FxRobot robot) {
        Alerts alerts = new Alerts();
        assertNotNull(alerts);
    }

}