package feedcosts;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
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
            ingredientstable.getItems().set(row, new Ingredient(old.ingredient(), old.description(), updatedPrice));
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
        List<FeedMix> feedMixes = defaultFeedMixes();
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
        return value != null && !item.isLeaf() && value.ingredients != null && !value.ingredients.isEmpty();
    }

    private static boolean isIngredientRow(TreeItem<FeedMix> item) {
        FeedMix value = item == null ? null : item.getValue();
        return value != null && item.isLeaf() && value.ingredients != null && !value.ingredients.isEmpty();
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
