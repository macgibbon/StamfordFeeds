
package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.testfx.util.WaitForAsyncUtils.asyncFx;
import static org.testfx.util.WaitForAsyncUtils.waitFor;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;
import static feedcosts.Util.*;

import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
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
    void configureLoggerFailurePath() {
        Logger testLogger = Logger.getLogger("feedcosts.ErrorCatcherTest.failure." + System.nanoTime());
        ByteArrayOutputStream errContent = new ByteArrayOutputStream();
        PrintStream testErr = new PrintStream(errContent);
        PrintStream originaErr = System.err;
        System.setErr(testErr);
        try {
        boolean configured = ErrorCatcher.configureLogger(
                testLogger,
                new File("unused"),
                LocalDateTime.of(2026, 12, 24, 0, 0),
                (pattern, limit, count, append) -> {
                    throw new IOException("Expected test failure");
                });

        assertFalse(configured);
        } finally {
            testErr.close();
            System.setErr(originaErr);
        }
        String errOutput = errContent.toString();
        assertTrue(errOutput.contains("Expected test failure"));
        ErrorCatcher emptyObject = new ErrorCatcher();
        assertNotNull(emptyObject);
    }

    
    @Test
    void browseData(FxRobot robot) throws Exception {
        robot.clickOn("Feed Mixes");
        robot.clickOn("Browse Data");
        waitForFxEvents();
    }

    private Optional<Window> findShowingAwtDialog(Predicate<Window> matcher) {
        /*
        Window[] windows = Window.getWindows();
        for (Window window : windows) {
            System.out.println("Window: " + window.getClass().getName() + ", showing: " + window.isShowing());
        }
        */
        Optional<Window> maybeDialog = Arrays.stream(Window.getWindows())
                .filter(Window::isShowing)
                .filter(matcher)
                .findFirst();
      //  System.out.println("Dialog " + (maybeDialog.isPresent() ? maybeDialog.get().getClass().getName() : "not found"));
        return maybeDialog;
    }
    
    private Optional<Window> loopTilShowingAwtDialog(Predicate<Window> matcher) {
       long startTime = System.currentTimeMillis();
       Optional<Window> maybeDialog = Optional.empty();
        while (System.currentTimeMillis()-startTime < 10000) {
            maybeDialog = findShowingAwtDialog(matcher);
            if (maybeDialog.isPresent()) {
               break;
            }
            delay(1);      
        }
        return maybeDialog;
    }
    
    @Test
    void printReport(FxRobot robot) throws Exception {
        File testFolder = new File(Model.APP_DATA_DIR.toFile(), "reports");
        testFolder.mkdirs();
        long beforeCount;
        try (Stream<Path> files = Files.list(testFolder.toPath())) {
            files.map(Path::toFile)
                    .filter(file -> file.getName().toLowerCase().startsWith("test"))
                    .forEach(File::delete);
        }
        robot.clickOn("Feed Mixes");
        robot.clickOn("Print");

        Optional<Window> maybePrintDialog = loopTilShowingAwtDialog(window -> true);
        if (maybePrintDialog.isEmpty()) {
            fail("Print dialog did not appear within 20 seconds");
        }
        Window printDialog = maybePrintDialog.get();
        printDialog.toFront();
        printDialog.requestFocus();
        java.awt.Robot awtRobot = new java.awt.Robot();
        delay(2);
        awtRobot.keyPress(KeyEvent.VK_ENTER);
        awtRobot.keyRelease(KeyEvent.VK_ENTER);
       
        delay(2);
        awtRobot.keyPress(KeyEvent.VK_T);
        awtRobot.keyRelease(KeyEvent.VK_T);
        awtRobot.keyPress(KeyEvent.VK_E);
        awtRobot.keyRelease(KeyEvent.VK_E);
        awtRobot.keyPress(KeyEvent.VK_S);
        awtRobot.keyRelease(KeyEvent.VK_S);
        awtRobot.keyPress(KeyEvent.VK_T);
        awtRobot.keyRelease(KeyEvent.VK_T);
        awtRobot.keyPress(KeyEvent.VK_ENTER);
        awtRobot.keyRelease(KeyEvent.VK_ENTER);
        delay(2);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        delay(2);
        awtRobot.keyPress(KeyEvent.VK_ENTER);
        awtRobot.keyRelease(KeyEvent.VK_ENTER);
      
        waitForFxEvents();
        delay(22);  
    }
    
    @Test
    void cancelprintReport(FxRobot robot) throws Exception {
        File testFolder = new File(Model.APP_DATA_DIR.toFile(), "reports");
        testFolder.mkdirs();
        long beforeCount;
        try (Stream<Path> files = Files.list(testFolder.toPath())) {
            files.map(Path::toFile)
                    .filter(file -> file.getName().toLowerCase().startsWith("test"))
                    .forEach(File::delete);
        }
        robot.clickOn("Feed Mixes");
        robot.clickOn("Print");

        Optional<Window> maybePrintDialog = loopTilShowingAwtDialog(window -> true);
        if (maybePrintDialog.isEmpty()) {
            fail("Print dialog did not appear within 20 seconds");
        }
        Window printDialog = maybePrintDialog.get();
        printDialog.toFront();
        printDialog.requestFocus();
        java.awt.Robot awtRobot = new java.awt.Robot();
        delay(2);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);

        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        awtRobot.keyPress(KeyEvent.VK_TAB);
        awtRobot.keyRelease(KeyEvent.VK_TAB);
        
        awtRobot.keyPress(KeyEvent.VK_ENTER);
        awtRobot.keyRelease(KeyEvent.VK_ENTER);
       
        delay(2);
       
    }

    @Test
    void printPdfException(FxRobot robot) {
        Exception exception = null;
        try {
            Util.reflectiveGetMethod(controller, "printPdfFile").invoke(controller, new Object[] { null });
        } catch (IllegalAccessException | InvocationTargetException e) {
           exception = e;
        }
        assertTrue(exception != null);
        InvocationTargetException ite = (InvocationTargetException) exception;
        assertTrue((ite.getTargetException() instanceof RuntimeException ));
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
        waitForFxEvents();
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

        double amount = Model.getInstance().getFeedMixes().get("Stamford Egg Layer").getIngredients()
                .get("Oyster Shells").doubleValue();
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

        double amount = Model.getInstance().getFeedMixes().get("HOG GROWER 18% BULK").getIngredients().get("CORN")
                .doubleValue();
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
    void testErrorCatchNotPlatformThread(FxRobot robot) {
        ErrorCatcher.handle(Thread.currentThread(), new RuntimeException("background thread test exception!"));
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