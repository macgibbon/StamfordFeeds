package feedcosts;

import static feedcosts.Alerts.showAddFeedIngredientWarning;
import static feedcosts.Alerts.showDeleteFeedIngredientWarning;
import static feedcosts.Alerts.showDeleteFeedMixWarning;
import static feedcosts.Alerts.showDeleteWarning;
import static feedcosts.Alerts.showFeedIngredientInputError;
import static feedcosts.Alerts.showFeedMixInputError;
import static feedcosts.Alerts.showInputError;

import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Function;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

public class MainController implements Initializable {
    private static final double POUNDS_PER_TON = 2000.0;
    
    private final Model model = Model.getInstance();

    @FXML
    private TreeTableView<FeedMix> feedmixtable;

    @FXML
    private TableView<Ingredient> ingredientstable;
    
    @FXML
    private Button btndeleteingredient;
    
    @FXML
    private Button btndeletefeedmix;
    
    @FXML
    private Button btndeletefeedingredient;
    
    @FXML
    private Button btnaddfeedingredient;

    @FXML
    private Button btnsave1;

    @FXML
    private Button btnsave2;

    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeIngredientsTable();
        initializeFeedMixTreeTable();
        btndeleteingredient.disableProperty().bind(ingredientstable.getSelectionModel().selectedItemProperty().isNull());
        BooleanBinding isMixRowBinding = Bindings.createBooleanBinding(() -> isMixRow(feedmixtable.getSelectionModel().selectedItemProperty().get()), feedmixtable.getSelectionModel().selectedItemProperty());
        BooleanBinding isIngredientBinding = Bindings.createBooleanBinding(() -> isIngredientRow(feedmixtable.getSelectionModel().selectedItemProperty().get()), feedmixtable.getSelectionModel().selectedItemProperty());
        btndeletefeedmix.disableProperty().bind(isMixRowBinding.not());
        btndeletefeedingredient.disableProperty().bind(isIngredientBinding);
        btnaddfeedingredient.disableProperty().bind(isMixRowBinding.not());
        btnsave1.disableProperty().bind(model.isDirty.not());
        btnsave2.disableProperty().bind(model.isDirty.not());
    }

    @SuppressWarnings("unchecked")
    private void initializeIngredientsTable() {
        Model savedModel = Model.loadFromDisk();
        model.setIngredients(savedModel.getIngredients());
        model.setFeedMixes(savedModel.getFeedMixes());
        model.setDirty(false);
        ingredientstable.setEditable(true);       
        
        TableColumn<Ingredient, Object> ingredientColumn = new TableColumn<>("Ingredient");
        ingredientColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().name()));
        ingredientColumn.setPrefWidth(estimatedDoubleHeaderWidth(ingredientColumn.getText()));
        ingredientColumn.setCellFactory((data) -> new IngredientTableCell(data));        
        
        TableColumn<Ingredient, Object> descriptionColumn = new TableColumn<>("Description");
        descriptionColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().description()));
        descriptionColumn.setPrefWidth(estimatedDoubleHeaderWidth(descriptionColumn.getText()));
        descriptionColumn.setCellFactory((data) -> new IngredientTableCell(data)); 
        
        TableColumn<Ingredient, Double> pricePerTonColumn = new TableColumn<>("Price / Ton");
        pricePerTonColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().pricePerTon()));
        pricePerTonColumn.setPrefWidth(estimatedDoubleHeaderWidth("Price / Ton"));     
        pricePerTonColumn.setCellFactory(TextFieldTableCell.forTableColumn(stringToPriceConverter()));
        
        pricePerTonColumn.setEditable(true);
        pricePerTonColumn.setOnEditCommit(event -> {
            int row = event.getTablePosition().getRow();
            Ingredient old = ingredientstable.getItems().get(row);
            double updatedPrice = event.getNewValue();
            Ingredient updatedIngredient = new Ingredient(old.name(), old.description(), updatedPrice);    
            model.put(updatedIngredient.name(), updatedIngredient);
            //initializeFeedMixTreeTable();
        });
        
        ingredientstable.getColumns().clear();        
        TableColumn<Ingredient, String> emptyColumn = new TableColumn<>("");        
        ingredientstable.getColumns().addAll(ingredientColumn, descriptionColumn, pricePerTonColumn,emptyColumn);  
        ingredientstable.setItems(model.ingredientList);
    }
    
    @SuppressWarnings("unchecked")
    private void initializeFeedMixTreeTable() { 
        feedmixtable.getColumns().clear();
        TreeTableColumn<FeedMix, String> feedMixNameColumn = createTextColumn("Feed Mix", 200, item -> isMixRow(item) ? item.getValue().feedMixName : "");
        TreeTableColumn<FeedMix, String> shortNameColumn = createTextColumn("Ingredient", 90,  item -> ingredientShortName(item));
        TreeTableColumn<FeedMix, String> ingredientColumn = createTextColumn("Description", 270, item -> {
            String ingredientName = ingredientShortName(item);
            if (ingredientName == null) {
                return "";
            }
            String description = model.getDescription(ingredientName);
            return description;
        });

        TreeTableColumn<FeedMix, Double> amountColumn = createNumberColumn("Amount (lbs)", 70, 90, 110,  MainController::ingredientAmount, MainController::formatAmount);

        TreeTableColumn<FeedMix, Double> ingredientCostColumn = createNumberColumn("Contribution $/ton", 110, 130, 160, item -> {
                    String ingredientName = ingredientShortName(item);
                    if (ingredientName == null) {
                        return null;
                    }
                    Double amount = ingredientAmount(item);
                    Double pricePerTon = model.getPriceTon(ingredientName);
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
            	String ingredientName = entry.getKey();
                Double pricePerTon = model.getPriceTon(ingredientName);;
              
                if (pricePerTon == null || entry.getValue() == null) {
                    return 0.0;
                }
                return (pricePerTon * entry.getValue()) / POUNDS_PER_TON;
            }).sum();
        }, MainController::formatCurrency);

        feedmixtable.getColumns().addAll(feedMixNameColumn, costColumn, shortNameColumn, ingredientColumn, amountColumn, ingredientCostColumn, createSpacerColumn());      
        feedmixtable.rootProperty().bind(model.root);
        feedmixtable.setShowRoot(false);
        feedmixtable.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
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
            model.put(ingredient.name(), ingredient);
         
        });
    }

    @FXML
    private void onDeleteIngredient() {
        Ingredient selectedIngredient = ingredientstable.getSelectionModel().getSelectedItem();
        String selectedName = selectedIngredient.name();
        if (model.isIngredientUsed(selectedName)) {
            showDeleteWarning("Cannot delete ingredient '" + selectedName + "' because it is used in feed mixes!");
            return;
        }        
        model.removeIngredient(selectedIngredient.name());
        //initializeFeedMixTreeTable();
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
            if (model.containsFeedMix(feedMixName)) {
                showFeedMixInputError("Feed mix name already exists.");
                return null;
            }
            return new FeedMix(feedMixName, Map.of());
        });

        dialog.showAndWait().ifPresent(feedMix -> {
            model.putFeedMix(feedMix);
         //   initializeFeedMixTreeTable();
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
        model.removeFeedMix(selectedFeedMix.feedMixName);   
    }

    @FXML
    private void onAddFeedIngredient() {
        FeedMix selectedFeedMix = resolveSelectedFeedMix();
        if (selectedFeedMix == null) {
            showAddFeedIngredientWarning("Select a feed mix row first.");
            return;
        }
        if (model.ingredientList.isEmpty()) {
            showAddFeedIngredientWarning("No ingredients available. Add ingredients first.");
            return;
        }

        Dialog<FeedMixComponent> dialog = new Dialog<>();
        dialog.setTitle("Add Feed Ingredient");
        dialog.setHeaderText("Add ingredient to " + selectedFeedMix.feedMixName);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Ingredient> ingredientSelector = new ComboBox<>(model.ingredientList);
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
            Ingredient ingredient = ingredientSelector.getValue();
            if (ingredient == null) {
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
                return new FeedMixComponent(ingredient, amount);
            } catch (NumberFormatException ex) {
                showFeedIngredientInputError("Amount must be a valid number.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(input -> {
            model.addFeedIngredient(selectedFeedMix, input);
          //  initializeFeedMixTreeTable();
        });
    }

    @FXML
    private void onDeleteFeedIngredient() {
        TreeItem<FeedMix> selectedItem = feedmixtable.getSelectionModel().getSelectedItem();
        if (!isIngredientRow(selectedItem)) {
            showDeleteFeedIngredientWarning("Select a feed ingredient row to delete.");
            return;
        }
        String ingredientName = ingredientShortName(selectedItem);        
        model.removeIngredient(ingredientName);
     //   initializeFeedMixTreeTable();
    }

    @FXML
    private void onSaveCosts() throws IOException {
        model.save();  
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

    private StringConverter<Double> stringToPriceConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Double value) {
                return formatAmount(value.doubleValue());
            }

            @Override
            public Double fromString(String value) {
                return Double.parseDouble(value.trim());
            }
        };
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
        return value != null && value instanceof FeedMix;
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
