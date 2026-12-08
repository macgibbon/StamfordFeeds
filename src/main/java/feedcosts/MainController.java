package feedcosts;

import java.io.File;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Function;
import java.util.stream.Collectors;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import static feedcosts.Utility.*;

public class MainController implements Initializable {
    private static final double POUNDS_PER_TON = 2000.0;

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

    private void initializeIngredientsTable() {
        ingredientstable.setItems(FXCollections.observableArrayList(defaultIngredients()));
        ingredientstable.getColumns().clear();
        Arrays.stream(Ingredient.class.getRecordComponents()).forEach(field -> {
            String name = field.getName().substring(0, 1).toUpperCase() + field.getName().substring(1);
            if ("PricePerTon".equals(name)) {
                name = "Price / Ton";
            }
            TableColumn<Ingredient, Object> col = new TableColumn<>(name);
            col.setPrefWidth(estimatedDoubleHeaderWidth(name));
            col.setCellFactory((data) -> new IngredientTableCell(data));
            col.setCellValueFactory(data -> reflectiveAccessor(field, data));
            ingredientstable.getColumns().add(col);
        });
        TableColumn<Ingredient, String> emptyColumn = new TableColumn<>("");
        emptyColumn.setMinWidth(0);
        emptyColumn.setPrefWidth(1);
        emptyColumn.setMaxWidth(Double.MAX_VALUE);
        emptyColumn.setSortable(false);
        emptyColumn.setCellValueFactory(data -> new SimpleStringProperty(""));
        ingredientstable.getColumns().add(emptyColumn);
        // TableColumn<Ingredient, ?> symbolColumn =
        // ingredientstable.getColumns().get(1);
        // symbolColumn.setPrefWidth(200.0);
   //     ingredientstable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_LAST_COLUMN);
    }

    private void initializeFeedMixTable() {
        List<FeedMix> feedMixes = defaultFeedMixes();
        IngredientLookups lookups = buildIngredientLookups();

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
