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

    public static void showDeleteWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Ingredient");
        alert.setHeaderText("No ingredient selected");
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

    public static void showDeleteFeedMixWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Feed Mix");
        alert.setHeaderText("No feed mix selected");
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showAddFeedIngredientWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Add Feed Ingredient");
        alert.setHeaderText("Cannot add ingredient");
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

    public static void showDeleteFeedIngredientWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Feed Ingredient");
        alert.setHeaderText("Cannot delete ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    
}
