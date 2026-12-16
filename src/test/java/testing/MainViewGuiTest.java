package testing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.FeedMix;
import feedcosts.Model;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeTableView;
import javafx.stage.Stage;

abstract class MainViewGuiTest extends ApplicationTest {

    private Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        resetApplicationUi();
        stage.show();
    }

    @BeforeEach
    void resetStateBeforeEachTest() {
        interact(this::resetApplicationUi);
        WaitForAsyncUtils.waitForFxEvents();
    }

    private void resetApplicationUi() {
        try {
            seedModelForUiTests();
            Parent root = FXMLLoader.load(getClass().getResource("/feedcosts/MainView.fxml"));
            primaryStage.setScene(new Scene(root, 1100, 800));
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private void seedModelForUiTests() throws Exception {
        Model model = Model.getInstance();
        TreeMap<String, feedcosts.Ingredient> ingredients = new TreeMap<>();
        ingredients.put("Corn20", new feedcosts.Ingredient("Corn20", "Corn Meal (20%)", 300.0));
        ingredients.put("SOY48", new feedcosts.Ingredient("SOY48", "Soybean Meal (48%)", 400.0));
        ingredients.put("CornP60", new feedcosts.Ingredient("CornP60", "Corn Protein Meal (60%)", 500.0));
        ingredients.put("Oats", new feedcosts.Ingredient("Oats", "Rolled Oats", 600.0));
        ingredients.put("Canola", new feedcosts.Ingredient("Canola", "Canola Meal (48%)", 700.0));

        TreeMap<String, FeedMix> feedMixes = new TreeMap<>();
        feedMixes.put("lowDairyMix", new FeedMix("lowDairyMix", Map.of("Corn20", 1500.0, "Oats", 400.0, "SOY48", 100.0)));
        feedMixes.put("MidDairyMix", new FeedMix("MidDairyMix", Map.of("Corn20", 1500.0, "Oats", 300.0, "SOY48", 200.0)));
        feedMixes.put("HighDairyMix", new FeedMix("HighDairyMix", Map.of("Corn20", 1400.0, "Oats", 200.0, "SOY48", 300.0, "CornP60", 200.0)));

        model.setIngredients(ingredients);
        model.setFeedMixes(feedMixes);
        model.save();
    }

    protected List<TextField> dialogTextFields() {
        WaitForAsyncUtils.waitForFxEvents();
        List<TextField> fields = new ArrayList<>(lookup(".dialog-pane .text-field").queryAllAs(TextField.class));
        fields.sort(Comparator.comparingDouble(TextField::getLayoutY));
        return fields;
    }

    protected TreeTableView<FeedMix> selectFeedMixTabAndGetTable() {
        TabPane tabPane = lookup("#tabpane").query();
        interact(() -> tabPane.getSelectionModel().select(1));
        WaitForAsyncUtils.waitForFxEvents();
        return lookup("#feedmixtable").query();
    }

}
