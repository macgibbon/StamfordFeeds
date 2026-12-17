package testing;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import feedcosts.DefaultsLoader;
import feedcosts.ErrorCatcher;
import feedcosts.FeedMix;
import feedcosts.MainApp;
import feedcosts.MainController;
import feedcosts.Model;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeTableView;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

abstract class MainViewGuiTest extends ApplicationTest {

    private static Stage currentStage;
    protected MainController controller;
    private DefaultsLoader defaultsLoader;
    private ErrorCatcher errorCatcher;


    @Override
    public void start(Stage primaryStage) {
        SimpleStringProperty version = new SimpleStringProperty("Development IDE");
        File userHome = new File(System.getProperty("user.home"));
        File appDir = new File(userHome, ".feedcosts");
        appDir.mkdirs();
        try {
          
            defaultsLoader = new DefaultsLoader(appDir);
            defaultsLoader.loadDefaults();
            errorCatcher = new ErrorCatcher(appDir, primaryStage); 

            version.set("Feed Coster " + System.getProperty("jpackage.app-version", "Development"));
            primaryStage.titleProperty().bind(version);
            
            currentStage = primaryStage;
            URL resource = MainApp.class.getResource("MainView.fxml");
            FXMLLoader loader = new FXMLLoader(resource);
            BorderPane root = (BorderPane) loader.load();
            controller = loader.getController();
           
            Rectangle2D primScreenBounds = Screen.getPrimary().getVisualBounds();
            double width = primScreenBounds.getWidth();
            double height = primScreenBounds.getHeight();
            primaryStage.setX(width / 20.0);
            primaryStage.setY(height / 20.0);
            Scene scene = new Scene(root, width * 0.9, height * 0.9);
            scene.getStylesheets().add(getClass().getResource("/feedcosts/styles.css").toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Throwable t) {
            errorCatcher.showErrorDialog(Thread.currentThread(), t);
            Platform.exit();
        }
        finally {
           errorCatcher.close();
        }
    }

    @BeforeEach
    void resetStateBeforeEachTest() {
        interact(this::resetApplicationUi);
        WaitForAsyncUtils.waitForFxEvents();
    }

    private void resetApplicationUi() {
        try {
            Model model = Model.getInstance();
            Model savedModel = Model.loadFromDisk();
            model.setIngredients(savedModel.getIngredients());
            model.setFeedMixes(savedModel.getFeedMixes());
            model.setDirty(false);
    //        Model.getInstance().feedMixes.clear();
            Parent root = FXMLLoader.load(getClass().getResource("/feedcosts/MainView.fxml"));
            currentStage.setScene(new Scene(root, 1100, 800));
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
