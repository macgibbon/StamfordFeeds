package testing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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
            Model.getInstance().clearIngredients();
    //        Model.getInstance().feedMixes.clear();
            Parent root = FXMLLoader.load(getClass().getResource("/feedcosts/MainView.fxml"));
            primaryStage.setScene(new Scene(root, 1100, 800));
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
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
