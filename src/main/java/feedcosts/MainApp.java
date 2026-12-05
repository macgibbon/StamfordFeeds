package feedcosts;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MainApp extends Application {
	@Override
	public void start(Stage stage) {
		stage.setTitle("Stamford Feeds");
		stage.setScene(new Scene(new StackPane(new Label("Stamford Feeds")), 640, 480));
		stage.show();
	}
}
