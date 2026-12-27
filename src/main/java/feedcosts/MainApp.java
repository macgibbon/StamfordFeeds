package feedcosts;

import static feedcosts.ErrorCatcher.show;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class MainApp extends Application {

    private static Stage currentStage;
    protected MainController controller;
    private DefaultsLoader defaultsLoader;

    public static SimpleStringProperty version = new SimpleStringProperty("Development IDE");

    @Override
    public void start(Stage primaryStage) throws FileNotFoundException {

        File userHome = new File(System.getProperty("user.home"));
        File appDir = new File(userHome, ".feedcosts");
        appDir.mkdirs();
        try {
            Thread.setDefaultUncaughtExceptionHandler((Thread t, Throwable e) ->  show(Thread.currentThread(), e));
            loadDefaults(appDir);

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
            primaryStage.getIcons().setAll(loadAppIcons());
            primaryStage.show();
        } catch (Throwable t1) {
            ErrorCatcher.log(t1);
        //    Platform.exit();
        }
    }

    private static List<Image> loadAppIcons() {
        List<Image> icons = new ArrayList<>();
        String[] iconResources = {
            "/feedcosts/corn-dollar-icon-16.png",
            "/feedcosts/corn-dollar-icon-32.png",
            "/feedcosts/corn-dollar-icon-64.png",
            "/feedcosts/corn-dollar-icon-128.png",
            "/feedcosts/corn-dollar-icon-256.png"
        };

        for (String iconResource : iconResources) {
            URL resource = MainApp.class.getResource(iconResource);
            if (resource != null) {
                icons.add(new Image(resource.toExternalForm()));
            }
        }

        return icons;
    }

    protected void loadDefaults(File appDir) throws IOException {
        defaultsLoader = new DefaultsLoader(appDir);
        defaultsLoader.loadDefaults();
    }

    public static void main(String[] args) {
        launch(args);
    }

    public static void close() {
        Platform.runLater(() -> currentStage.close());
    }

}