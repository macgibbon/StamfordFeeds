package feedcosts;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

public class MainController implements Initializable {
    private static final double POUNDS_PER_TON = 2000.0;
    private final Model model = Model.getInstance();

    private record IngredientLookups(Map<String, Double> priceByShortName, Map<String, String> descriptionByShortName) {
    }

    private record FeedIngredientInput(String ingredientName, double amountLbs) {
    }

    @FXML
    private TreeTableView<FeedMix> feedmixtable;

    @FXML
    private TableView<Ingredient> ingredientstable;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeIngredientsTable();
        initializeFeedMixTable();
    }

    public void setCurrentDefaults(File currentDefaults) {
        // TODO Auto-generated method stub

    }

    @SuppressWarnings("unchecked")
    private void initializeIngredientsTable() {
        if (model.ingredients.isEmpty()) {
            defaultIngredients().forEach(ingredient -> model.ingredients.put(ingredient.ingredient(), ingredient));
        }
        refreshIngredientsTable();
        ingredientstable.setEditable(true);       
        
        TableColumn<Ingredient, Object> ingredientColumn = new TableColumn<>("Ingredient");
        ingredientColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().ingredient()));
        
        TableColumn<Ingredient, Object> descriptionColumn = new TableColumn<>("Description");
        descriptionColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().description()));
          
        ingredientstable.getColumns().clear();
        ingredientstable.getColumns().addAll(ingredientColumn, descriptionColumn);
        for (TableColumn<Ingredient, ?> tc : ingredientstable.getColumns()) {
            tc.setPrefWidth(estimatedDoubleHeaderWidth(tc.getText()));
            TableColumn<Ingredient, Object> typedColumn = (TableColumn<Ingredient, Object>) tc;
            typedColumn.setCellFactory((data) -> new IngredientTableCell(data));
        }
        
        TableColumn<Ingredient, Object> pricePerTonColumn = new TableColumn<>("Price / Ton");
        pricePerTonColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().pricePerTon()));
        pricePerTonColumn.setPrefWidth(estimatedDoubleHeaderWidth("Price / Ton"));     
        pricePerTonColumn.setCellFactory(TextFieldTableCell.forTableColumn(stringToPriceConverter()));
        
        pricePerTonColumn.setEditable(true);
        pricePerTonColumn.setOnEditCommit(event -> {
            int row = event.getTablePosition().getRow();
            Ingredient old = ingredientstable.getItems().get(row);
            Object raw = event.getNewValue();
            double updatedPrice = raw instanceof Number number ? number.doubleValue()
                    : Double.parseDouble(raw.toString());
            Ingredient updatedIngredient = new Ingredient(old.ingredient(), old.description(), updatedPrice);
            ingredientstable.getItems().set(row, updatedIngredient);
            model.ingredients.put(updatedIngredient.ingredient(), updatedIngredient);
            initializeFeedMixTable();
        });
        ingredientstable.getColumns().add(pricePerTonColumn);
        
        TableColumn<Ingredient, String> emptyColumn = new TableColumn<>("");
        ingredientstable.getColumns().add(emptyColumn);
    }

    @FXML
    private void onAddIngredient() {
        Dialog<Ingredient> dialog = new Dialog<>();
        dialog.setTitle("Add Ingredient");
        dialog.setHeaderText("Enter ingredient details");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField ingredientField = new TextField();
        TextField descriptionField = new TextField();
        TextField pricePerTonField = new TextField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Ingredient"), 0, 0);
        grid.add(ingredientField, 1, 0);
        grid.add(new Label("Description"), 0, 1);
        grid.add(descriptionField, 1, 1);
        grid.add(new Label("Price / Ton"), 0, 2);
        grid.add(pricePerTonField, 1, 2);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            String ingredientName = ingredientField.getText() == null ? "" : ingredientField.getText().trim();
            String description = descriptionField.getText() == null ? "" : descriptionField.getText().trim();
            String priceText = pricePerTonField.getText() == null ? "" : pricePerTonField.getText().trim();
            if (ingredientName.isEmpty() || description.isEmpty() || priceText.isEmpty()) {
                showInputError("All fields are required.");
                return null;
            }
            try {
                double pricePerTon = Double.parseDouble(priceText);
                return new Ingredient(ingredientName, description, pricePerTon);
            } catch (NumberFormatException ex) {
                showInputError("Price / Ton must be a valid number.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(ingredient -> {
            model.ingredients.put(ingredient.ingredient(), ingredient);
            refreshIngredientsTable();
            initializeFeedMixTable();
        });
    }

    @FXML
    private void onDeleteIngredient() {
        Ingredient selectedIngredient = ingredientstable.getSelectionModel().getSelectedItem();
        if (selectedIngredient == null) {
            showDeleteWarning("Select an ingredient to delete.");
            return;
        }
        model.ingredients.remove(selectedIngredient.ingredient());
        refreshIngredientsTable();
        initializeFeedMixTable();
    }

    @FXML
    private void onAddFeedMix() {
        Dialog<FeedMix> dialog = new Dialog<>();
        dialog.setTitle("Add Feed Mix");
        dialog.setHeaderText("Enter feed mix details");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField feedMixNameField = new TextField();
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Feed Mix Name"), 0, 0);
        grid.add(feedMixNameField, 1, 0);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            String feedMixName = feedMixNameField.getText() == null ? "" : feedMixNameField.getText().trim();
            if (feedMixName.isEmpty()) {
                showFeedMixInputError("Feed mix name is required.");
                return null;
            }
            if (model.feedMixes.containsKey(feedMixName)) {
                showFeedMixInputError("Feed mix name already exists.");
                return null;
            }
            return new FeedMix(feedMixName, Map.of());
        });

        dialog.showAndWait().ifPresent(feedMix -> {
            model.createFeedMix(feedMix);
            initializeFeedMixTable();
        });
    }

    @FXML
    private void onDeleteFeedMix() {
        TreeItem<FeedMix> selectedItem = feedmixtable.getSelectionModel().getSelectedItem();
        if (!isTopLevelMixRow(selectedItem)) {
            showDeleteFeedMixWarning("Select a feed mix row to delete.");
            return;
        }
        FeedMix selectedFeedMix = selectedItem.getValue();
        if (selectedFeedMix == null) {
            showDeleteFeedMixWarning("Select a feed mix row to delete.");
            return;
        }
        model.feedMixes.remove(selectedFeedMix.feedMixName);
        initializeFeedMixTable();
    }

    @FXML
    private void onAddFeedIngredient() {
        FeedMix selectedFeedMix = resolveSelectedFeedMix();
        if (selectedFeedMix == null) {
            showAddFeedIngredientWarning("Select a feed mix row first.");
            return;
        }
        if (model.ingredients.isEmpty()) {
            showAddFeedIngredientWarning("No ingredients available. Add ingredients first.");
            return;
        }

        Dialog<FeedIngredientInput> dialog = new Dialog<>();
        dialog.setTitle("Add Feed Ingredient");
        dialog.setHeaderText("Add ingredient to " + selectedFeedMix.feedMixName);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<String> ingredientSelector = new ComboBox<>(FXCollections.observableArrayList(model.ingredients.keySet()));
        ingredientSelector.getSelectionModel().selectFirst();
        TextField amountField = new TextField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Ingredient"), 0, 0);
        grid.add(ingredientSelector, 1, 0);
        grid.add(new Label("Amount (lbs)"), 0, 1);
        grid.add(amountField, 1, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            String ingredientName = ingredientSelector.getValue();
            if (ingredientName == null || ingredientName.isBlank()) {
                showFeedIngredientInputError("Choose an ingredient.");
                return null;
            }
            String amountText = amountField.getText() == null ? "" : amountField.getText().trim();
            if (amountText.isEmpty()) {
                showFeedIngredientInputError("Amount is required.");
                return null;
            }
            try {
                double amount = Double.parseDouble(amountText);
                if (amount <= 0.0) {
                    showFeedIngredientInputError("Amount must be greater than zero.");
                    return null;
                }
                return new FeedIngredientInput(ingredientName, amount);
            } catch (NumberFormatException ex) {
                showFeedIngredientInputError("Amount must be a valid number.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(input -> {
            Map<String, Double> updatedIngredients = new TreeMap<>(selectedFeedMix.ingredients);
            updatedIngredients.put(input.ingredientName(), input.amountLbs());
            model.updateFeedMix(new FeedMix(selectedFeedMix.feedMixName, updatedIngredients));
            initializeFeedMixTable();
        });
    }

    @FXML
    private void onDeleteFeedIngredient() {
        TreeItem<FeedMix> selectedItem = feedmixtable.getSelectionModel().getSelectedItem();
        if (!isIngredientRow(selectedItem)) {
            showDeleteFeedIngredientWarning("Select a feed ingredient row to delete.");
            return;
        }

        TreeItem<FeedMix> parentMixNode = selectedItem.getParent();
        if (!isTopLevelMixRow(parentMixNode) || parentMixNode.getValue() == null) {
            showDeleteFeedIngredientWarning("Could not resolve parent feed mix.");
            return;
        }

        String ingredientName = ingredientShortName(selectedItem);
        if (ingredientName == null) {
            showDeleteFeedIngredientWarning("Could not resolve selected ingredient.");
            return;
        }

        FeedMix parentFeedMix = parentMixNode.getValue();
        Map<String, Double> updatedIngredients = new TreeMap<>(parentFeedMix.ingredients);
        updatedIngredients.remove(ingredientName);
        model.updateFeedMix(new FeedMix(parentFeedMix.feedMixName, updatedIngredients));
        initializeFeedMixTable();
    }

    private void refreshIngredientsTable() {
        ingredientstable.setItems(FXCollections.observableArrayList(model.ingredients.values()));
    }

    private void showInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Ingredient");
        alert.setHeaderText("Could not add ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showDeleteWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Ingredient");
        alert.setHeaderText("No ingredient selected");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showFeedMixInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Feed Mix");
        alert.setHeaderText("Could not add feed mix");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showDeleteFeedMixWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Feed Mix");
        alert.setHeaderText("No feed mix selected");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showAddFeedIngredientWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Add Feed Ingredient");
        alert.setHeaderText("Cannot add ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showFeedIngredientInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Feed Ingredient");
        alert.setHeaderText("Could not add feed ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showDeleteFeedIngredientWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Delete Feed Ingredient");
        alert.setHeaderText("Cannot delete ingredient");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private FeedMix resolveSelectedFeedMix() {
        TreeItem<FeedMix> selectedItem = feedmixtable.getSelectionModel().getSelectedItem();
        if (selectedItem == null) {
            return null;
        }
        TreeItem<FeedMix> mixNode = isIngredientRow(selectedItem) ? selectedItem.getParent() : selectedItem;
        if (!isTopLevelMixRow(mixNode) || mixNode.getValue() == null) {
            return null;
        }
        return mixNode.getValue();
    }

    private StringConverter<Object> stringToPriceConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Object value) {
                if (value == null) {
                    return "";
                }
                if (value instanceof Number number) {
                    return formatAmount(number.doubleValue());
                }
                return value.toString();
            }

            @Override
            public Object fromString(String value) {
                return Double.parseDouble(value.trim());
            }
        };
    }

    @SuppressWarnings("unchecked")
    private void initializeFeedMixTable() {
        if (model.feedMixes.isEmpty()) {
            defaultFeedMixes().forEach(model::createFeedMix);
        }
        List<FeedMix> feedMixes = List.copyOf(model.feedMixes.values());
        IngredientLookups lookups = buildIngredientLookups();

        configureFeedMixContextMenu();

        feedmixtable.getColumns().clear();
        TreeTableColumn<FeedMix, String> feedMixNameColumn = createTextColumn("Feed Mix", 200,
                item -> isMixRow(item) ? item.getValue().feedMixName : "");
        TreeTableColumn<FeedMix, String> shortNameColumn = createTextColumn("Ingredient", 90,
                item -> ingredientShortName(item));
        TreeTableColumn<FeedMix, String> ingredientColumn = createTextColumn("Description", 270, item -> {
            String ingredientName = ingredientShortName(item);
            if (ingredientName == null) {
                return "";
            }
            String description = lookups.descriptionByShortName().get(ingredientName);
            return description == null ? "" : description;
        });

        TreeTableColumn<FeedMix, Double> amountColumn = createNumberColumn("Amount (lbs)", 70, 90, 110,
                MainController::ingredientAmount, MainController::formatAmount);

        TreeTableColumn<FeedMix, Double> ingredientCostColumn = createNumberColumn("Contribution $/ton", 110,
                130, 160, item -> {
                    String ingredientName = ingredientShortName(item);
                    Double amount = ingredientAmount(item);
                    if (ingredientName == null || amount == null) {
                        return null;
                    }
                    Double pricePerTon = lookups.priceByShortName().get(ingredientName);
                    if (pricePerTon == null) {
                        return null;
                    }
                    return (pricePerTon * amount) / POUNDS_PER_TON;
                }, MainController::formatCurrency);

        TreeTableColumn<FeedMix, Double> costColumn = createNumberColumn("Cost", 85, 100, 130, item -> {
            if (!isMixRow(item)) {
                return null;
            }
            FeedMix mix = item.getValue();
            return mix.ingredients.entrySet().stream().mapToDouble(entry -> {
                Double pricePerTon = lookups.priceByShortName().get(entry.getKey());
                if (pricePerTon == null || entry.getValue() == null) {
                    return 0.0;
                }
                return (pricePerTon * entry.getValue()) / POUNDS_PER_TON;
            }).sum();
        }, MainController::formatAmount);

        feedmixtable.getColumns().addAll(feedMixNameColumn, costColumn, shortNameColumn, ingredientColumn,
                amountColumn, ingredientCostColumn, createSpacerColumn());

        TreeItem<FeedMix> root = new TreeItem<>();
        feedMixes.forEach(feedMix -> {
            TreeItem<FeedMix> mixNode = new TreeItem<>(feedMix);
            feedMix.ingredients.forEach((ingredientName, amount) -> {
                FeedMix ingredientNode = new FeedMix(ingredientName, Map.of(ingredientName, amount));
                mixNode.getChildren().add(new TreeItem<>(ingredientNode));
            });
            root.getChildren().add(mixNode);
        });
        feedmixtable.setRoot(root);
        feedmixtable.setShowRoot(false);
        feedmixtable.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private void configureFeedMixContextMenu() {
        feedmixtable.setRowFactory(tv -> {
            TreeTableRow<FeedMix> row = new TreeTableRow<>();
            MenuItem actionItem = new MenuItem("Action");
            ContextMenu menu = new ContextMenu(actionItem);
            actionItem.setOnAction(event -> {
                TreeItem<FeedMix> selected = row.getTreeItem();
                if (selected == null) {
                    return;
                }
                if (selected.isLeaf()) {
                    System.out.println("delete ingredient");
                } else {
                    System.out.println("add ingredient");
                }
            });
            row.emptyProperty().addListener((obs, wasEmpty, isNowEmpty) -> {
                row.setContextMenu(isNowEmpty ? null : menu);
            });
            return row;
        });
    }

    private IngredientLookups buildIngredientLookups() {
        Map<String, Double> priceByShortName = ingredientstable.getItems().stream()
                .collect(Collectors.toMap(Ingredient::ingredient, Ingredient::pricePerTon, (a, b) -> b));
        Map<String, String> descriptionByShortName = ingredientstable.getItems().stream()
                .collect(Collectors.toMap(Ingredient::ingredient, Ingredient::description, (a, b) -> b));
        return new IngredientLookups(priceByShortName, descriptionByShortName);
    }

    private static List<Ingredient> defaultIngredients() {
        return List.of(new Ingredient("Corn20", "Corn Meal (20%)", 300.00),
                new Ingredient("SOY48", "Soybean Meal (48%)", 392.00),
                new Ingredient("CornP60", "Corn Protein Meal (60%)", 615.00),
                new Ingredient("Oats", "Rolled Oats", 500.0), new Ingredient("Canola", "Canola Meal (48%)", 360.00));
    }

    private static List<FeedMix> defaultFeedMixes() {
        return List.of(new FeedMix("lowDairyMix", Map.of("Corn20", 1500.0, "Oats", 400.0, "SOY48", 100.0)),
                new FeedMix("MidDairyMix", Map.of("Corn20", 1500.0, "Oats", 300.0, "SOY48", 200.0)),
                new FeedMix("HighDairyMix", Map.of("Corn20", 1400.0, "Oats", 200.0, "SOY48", 300.0, "CornP60", 200.0)));
    }

    private static TreeTableColumn<FeedMix, String> createTextColumn(String title, double prefWidth,
            Function<TreeItem<FeedMix>, String> resolver) {
        TreeTableColumn<FeedMix, String> column = new TreeTableColumn<>(title);
        column.setPrefWidth(prefWidth);
        column.setCellValueFactory(data -> {
            String value = resolver.apply(data.getValue());
            return new SimpleStringProperty(value == null ? "" : value);
        });
        return column;
    }

    private static TreeTableColumn<FeedMix, Double> createNumberColumn(String title, double minWidth, double prefWidth,
            double maxWidth, Function<TreeItem<FeedMix>, Double> resolver, Function<Double, String> formatter) {
        TreeTableColumn<FeedMix, Double> column = new TreeTableColumn<>(title);
        column.setMinWidth(minWidth);
        column.setPrefWidth(prefWidth);
        column.setMaxWidth(maxWidth);
        column.setCellValueFactory(data -> new SimpleObjectProperty<>(resolver.apply(data.getValue())));
        column.setCellFactory(col -> new TreeTableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setAlignment(Pos.CENTER_RIGHT);
                setText(empty || item == null ? "" : formatter.apply(item));
            }
        });
        return column;
    }

    private static TreeTableColumn<FeedMix, String> createSpacerColumn() {
        TreeTableColumn<FeedMix, String> column = new TreeTableColumn<>("");
        column.setMinWidth(0);
        column.setPrefWidth(1);
        column.setMaxWidth(Double.MAX_VALUE);
        column.setSortable(false);
        column.setCellValueFactory(data -> new SimpleStringProperty(""));
        return column;
    }

    private static boolean isMixRow(TreeItem<FeedMix> item) {
        FeedMix value = item == null ? null : item.getValue();
        return value != null && isTopLevelMixRow(item);
    }

    private static boolean isIngredientRow(TreeItem<FeedMix> item) {
        FeedMix value = item == null ? null : item.getValue();
        return value != null && item.isLeaf() && value.ingredients != null && value.ingredients.size() == 1
                && value.ingredients.containsKey(value.feedMixName);
    }

    private static boolean isTopLevelMixRow(TreeItem<FeedMix> item) {
        return item != null && item.getParent() != null && item.getParent().getParent() == null;
    }

    private static String ingredientShortName(TreeItem<FeedMix> item) {
        if (!isIngredientRow(item)) {
            return null;
        }
        return item.getValue().ingredients.firstKey();
    }

    private static Double ingredientAmount(TreeItem<FeedMix> item) {
        if (!isIngredientRow(item)) {
            return null;
        }
        return item.getValue().ingredients.values().iterator().next();
    }

    private static String formatAmount(Double value) {
        return String.format("%.2f", value);
    }

    private static String formatCurrency(Double value) {
        return String.format("$%.2f", value);
    }

    private static double estimatedDoubleHeaderWidth(String headerText) {        
        Text textNode = new Text(headerText); 
        textNode.setFont(Font.getDefault()); // Uses the default 12px System font

        // Retrieve the width in pixels
        double widthInPixels = textNode.getLayoutBounds().getWidth();
        return widthInPixels*3;
    }
}
