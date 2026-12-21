package feedcosts;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintStream;
import java.net.URL;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class MainApp extends Application {
    //Todo: Add pig sample feed mix.
    //Todo: add custum icon for the app.

    private static Stage currentStage;
    protected MainController controller;
    private DefaultsLoader defaultsLoader;
    private ErrorCatcher errorCatcher;
    public static SimpleStringProperty version = new SimpleStringProperty("Development IDE");

    @Override
    public void start(Stage primaryStage) throws FileNotFoundException {

        File userHome = new File(System.getProperty("user.home"));
        File appDir = new File(userHome, ".feedcosts");
        appDir.mkdirs();
        try {
            errorCatcher = new ErrorCatcher(appDir);
            defaultsLoader = new DefaultsLoader(appDir);
            defaultsLoader.loadDefaults();

            version.set("Feed Coster " + System.getProperty("jpackage.app-version", "Development"));
            primaryStage.titleProperty().bind(version);

            currentStage = primaryStage;
            URL resource = MainApp.class.getResource("MainView.fxml");
            FXMLLoader loader = new FXMLLoader(resource);
            BorderPane root = (BorderPane) loader.load();
            controller = loader.getController();
            primaryStage.setOnCloseRequest(event -> {
                controller.onSaveCosts();
            });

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
            File file = new File(userHome + "/.barcoder/StartupCrash.log");
            file.getParentFile().mkdirs();
            try (PrintStream fos = new PrintStream(file)) {
                t.printStackTrace(fos);
            }
                } finally {
            errorCatcher.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    public static void close() {
        Platform.runLater(() -> currentStage.close());
    }

}