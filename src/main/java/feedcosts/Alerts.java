package feedcosts;

import javafx.scene.control.Alert;

public class Alerts {    
    
    public static void showInputError(String message) {
        showError("Invalid Ingredient", "Could not add ingredient", message);
    }

    public static void showFeedMixInputError(String message) {
        showError("Invalid Feed Mix", "Could not add feed mix", message);
    }

    public static void showFeedIngredientInputError(String message) {
        showError("Invalid Feed Ingredient", "Could not add feed ingredient", message);
    }

    private static void showError(String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
}
