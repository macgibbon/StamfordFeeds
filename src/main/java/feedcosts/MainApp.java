package feedcosts;

import java.io.File;
import java.io.FileNotFoundException;
import java.net.URL;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

public class MainApp extends Application {

    private static Stage currentStage;
    protected MainController controller;
    private DefaultsLoader defaultsLoader;
    private ErrorCatcher errorCatcher;

    @Override
	public void start(Stage primaryStage) throws FileNotFoundException {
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
            primaryStage.setOnCloseRequest(event -> {
                handleCloseEvent(event);
            });


            primaryStage.show();
        } catch (Throwable t) {
           ErrorCatcher.printCrashLog(appDir, t);
        }
        finally {
           errorCatcher.close();
        }
	}

    private void handleCloseEvent(WindowEvent event) {
        if (Model.getInstance().isDirty.get()) {         
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Exit without saving?");
            alert.showAndWait().ifPresent(response -> {
                if (response != ButtonType.OK) {
                    // Prevents the window from closing
                    event.consume(); 
                }
            });
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    public static void close() {
        Platform.runLater(() -> currentStage.close());
    }

}