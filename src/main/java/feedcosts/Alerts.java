package feedcosts;

import javafx.scene.control.Alert;

public class Alerts {    
    
    public static void showInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Ingredient");
        alert.setHeaderText("Could not add ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showFeedMixInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Feed Mix");
        alert.setHeaderText("Could not add feed mix");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showFeedIngredientInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Feed Ingredient");
        alert.setHeaderText("Could not add feed ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }
    
}
