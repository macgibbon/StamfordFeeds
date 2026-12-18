package feedcosts;

import static feedcosts.Alerts.showAddFeedIngredientWarning;
import static feedcosts.Alerts.showDeleteWarning;
import static feedcosts.Alerts.showFeedIngredientInputError;
import static feedcosts.Alerts.showFeedMixInputError;
import static feedcosts.Alerts.showInputError;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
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
import javafx.scene.control.TreeTablePosition;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.control.cell.TextFieldTreeTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.StringConverter;
import javafx.util.converter.DefaultStringConverter;

public class MainController implements Initializable {
    private static final double POUNDS_PER_TON = 2000.0;
    
    private final Model model = Model.getInstance();

    @FXML
    private TreeTableView<MyTreeNode> feedmixtable;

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
        Model savedModel = Model.loadFromDisk();
        model.setIngredients(savedModel.getIngredients());
        model.setFeedMixes(savedModel.getFeedMixes());
        model.setDirty(false);
    
        initializeIngredientsTable();
        initializeFeedMixTreeTable();
        btndeleteingredient.disableProperty().bind(ingredientstable.getSelectionModel().selectedItemProperty().isNull());
        BooleanBinding isFeedMixBinding = Bindings.createBooleanBinding(() -> isFeedMixRow(feedmixtable.getSelectionModel().selectedItemProperty().get()), feedmixtable.getSelectionModel().selectedItemProperty());
        BooleanBinding isFeedMixComponentBinding = Bindings.createBooleanBinding(() -> isFeedMixComponentRow(feedmixtable.getSelectionModel().selectedItemProperty().get()), feedmixtable.getSelectionModel().selectedItemProperty());

        btndeletefeedmix.disableProperty().bind(isFeedMixBinding.not());
        btnaddfeedingredient.disableProperty().bind(isFeedMixBinding.not());
        btndeletefeedingredient.disableProperty().bind(isFeedMixComponentBinding.not());
        btnsave1.disableProperty().bind(model.isDirty.not());
        btnsave2.disableProperty().bind(model.isDirty.not());
    }

    private boolean isFeedMixRow(TreeItem<MyTreeNode> treeItem) {
        if (treeItem == null || treeItem.getValue() == null) {
            return false;
        }
        return treeItem.getValue() instanceof FeedMix;
    }
    
    private boolean isFeedMixComponentRow(TreeItem<MyTreeNode> treeItem) {
        if (treeItem == null || treeItem.getValue() == null) {
            return false;
        }
        return treeItem.getValue() instanceof FeedMixComponent;
    }

    @SuppressWarnings("unchecked")
    private void initializeIngredientsTable() {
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
        pricePerTonColumn.setCellFactory(TextFieldTableCell.forTableColumn(stringToAmountConverter()));
        
        pricePerTonColumn.setEditable(true);
        pricePerTonColumn.setOnEditCommit(event -> {
            int row = event.getTablePosition().getRow();
            Ingredient old = ingredientstable.getItems().get(row);
            double updatedPrice = event.getNewValue().doubleValue();
            Ingredient updatedIngredient = new Ingredient(old.name(), old.description(), updatedPrice);    
            model.putIngredient(updatedIngredient.name(), updatedIngredient);
            initializeFeedMixTreeTable();
        });
        
        ingredientstable.getColumns().clear();        
        TableColumn<Ingredient, String> emptyColumn = new TableColumn<>("");        
        ingredientstable.getColumns().addAll(ingredientColumn, descriptionColumn, pricePerTonColumn,emptyColumn);  
        ingredientstable.setItems(model.ingredientList);
    }
    
    @SuppressWarnings("unchecked")
    private void initializeFeedMixTreeTable() { 
        feedmixtable.getColumns().clear();
        feedmixtable.setEditable(true);
        feedmixtable.getSelectionModel().setCellSelectionEnabled(true);
        TreeTableColumn<MyTreeNode, String> feedMixNameColumn = new TreeTableColumn<>("Feed Mix Name");
        TreeTableColumn<MyTreeNode, String> costColumn = new TreeTableColumn<>("Feed Mix Cost");
        TreeTableColumn<MyTreeNode, String> shortNameColumn = new TreeTableColumn<>("Ingredient Name");
        TreeTableColumn<MyTreeNode, String> ingredientColumn = new TreeTableColumn<>("Ingredient Description");      
        TreeTableColumn<MyTreeNode, String> ingredientCostColumn = new TreeTableColumn<>("Ingredient Cost");
        TreeTableColumn<MyTreeNode, String> emptyColumn = new TreeTableColumn<>("");
        
        List<TreeTableColumn<MyTreeNode, String>> readonlyColumns = List.of(feedMixNameColumn, costColumn, shortNameColumn, ingredientColumn, ingredientCostColumn, emptyColumn);
        for (TreeTableColumn<MyTreeNode, String> column : readonlyColumns) {
            column.setCellValueFactory(data -> {
                MyTreeNode node = data.getValue().getValue();
                String header = column.getText();
                String cellValue = getStringValueForCell(node, header);
                return new SimpleStringProperty(cellValue);
            });            
            column.setCellFactory(col -> new TreeTableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setAlignment(Pos.CENTER_LEFT);
                    setText(empty || item == null ? "" : item);
                }
            });
           
        }
        TreeTableColumn<MyTreeNode, String> amountColumn = new TreeTableColumn<>("Ingredient Amount");
        amountColumn.setEditable(true);
        amountColumn.setCellFactory(col -> new TextFieldTreeTableCell<>(new DefaultStringConverter()) {
            @Override
            public void startEdit() {
                MyTreeNode node = getTableRow() == null ? null : getTableRow().getItem();
                if (node instanceof FeedMixComponent) {
                    super.startEdit();
                }
            }
        });
        amountColumn.setCellValueFactory(data -> {
            MyTreeNode node = data.getValue().getValue();
            double result = switch (node) {
                case FeedMixComponent feedMixComponent -> {
                    double amount = feedMixComponent.lbs();
                    yield amount;
                }
                case FeedMix feedMix -> {
                    double totalAmount = feedMix.getIngredients().values().stream().mapToDouble(Double::doubleValue).sum();
                    yield totalAmount;
                }
            };
            return new SimpleStringProperty(String.format("%.2f", result));
        });    
        
        amountColumn.setOnEditCommit(event -> {
            if (event.getRowValue().getValue() instanceof FeedMixComponent component) {
                try {
                    double newLbs = Double.parseDouble(event.getNewValue().trim());
                    String ingredientName = component.name();
                    String feedMixName = component.feedMixName();
                    
                    ObservableList<TreeTablePosition<MyTreeNode, ?>> selectedCell = feedmixtable.getSelectionModel().getSelectedCells();         
                    int selectedRow = selectedCell.get(0).getRow();                    
                    int selectedColumn = selectedCell.get(0).getColumn();
                    // this will update the model and rebuild the tree table, which will reset the selection, so we need to reselect the cell after updating
                    
                    List<String> expandedFeedMixNames = feedmixtable.getRoot().getChildren().stream()
                        .filter(treeItem -> treeItem.isExpanded())
                        .map(treeItem -> treeItem.getValue())
                        .map(treevalue -> (FeedMix)treevalue)
                        .map(feedMix -> feedMix.feedMixName)
                        .toList();
                    model.updateFeedIngredientAmount(feedMixName, ingredientName, newLbs);           
                    expandedFeedMixNames.forEach(feedMixNameToExpand -> {
                        feedmixtable.getRoot().getChildren().stream()
                            .filter(treeItem -> treeItem.getValue() instanceof FeedMix feedMix && feedMix.feedMixName.equals(feedMixNameToExpand))
                            .findFirst()
                            .ifPresent(treeItem -> treeItem.setExpanded(true));
                    });
                    feedmixtable.getSelectionModel().select(selectedRow, feedmixtable.getColumns().get(selectedColumn));
                } catch (NumberFormatException e) {
                    feedmixtable.refresh(); // Reverts visual text on invalid number
                }
            }
        });
        
        feedmixtable.getColumns().addAll(feedMixNameColumn, costColumn, shortNameColumn, ingredientColumn, amountColumn, ingredientCostColumn, emptyColumn); 
        
        feedmixtable.rootProperty().bind(model.root);
        feedmixtable.setShowRoot(false);
        feedmixtable.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private String getStringValueForCell(MyTreeNode node, String header) {
        String  cellValue = switch (node) {
            case null -> "";
            case FeedMix feedMix -> switch (header) {
                case "Feed Mix Name" -> feedMix.feedMixName;
                case "Feed Mix Cost" -> formatAmount(getTotalCost(feedMix));
                default -> "";
            };
            case FeedMixComponent feedMixComponent -> switch (header) {
                case "Ingredient Name" -> feedMixComponent.name();
                case "Ingredient Description" ->  feedMixComponent.description() ;
                case "Ingredient Amount" -> formatAmount(feedMixComponent.lbs());
                case "Ingredient Cost" -> {
                    Ingredient ingredient = model.getIngredient(feedMixComponent.name());
                    double cost = ingredient != null ? (ingredient.pricePerTon() / POUNDS_PER_TON) * feedMixComponent.lbs() : 0.0;
                    yield formatAmount(cost);
                }
                default -> "";
            };
            default -> "Unexpected value: ";
        };
        return cellValue;
    }


    private Double getTotalCost(FeedMix feedMix) {
        double totalCost = feedMix.getIngredients().entrySet().stream()
            .mapToDouble(entry -> {
                String ingredientName = entry.getKey();
                double amount = entry.getValue();
                Ingredient ingredient = model.getIngredient(ingredientName);
                if (ingredient != null) {
                    return (ingredient.pricePerTon() / POUNDS_PER_TON) * amount;
                }
                return 0.0;
            })
            .sum();
        return totalCost;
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
            model.putIngredient(ingredient.name(), ingredient);
         
        });
    }

    @FXML
    private void onDeleteIngredient() {
        Ingredient selectedIngredient = ingredientstable.getSelectionModel().getSelectedItem();
        if (selectedIngredient == null) {
            showDeleteWarning("Select an ingredient to delete.");
            return;
        }
        model.removeIngredient(selectedIngredient.name());
        initializeFeedMixTreeTable();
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
            initializeFeedMixTreeTable();
        });
    }

    @FXML
    private void onDeleteFeedMix() {
     
    }

    @FXML
    private void onAddFeedIngredient() {
        MyTreeNode selectedNode= feedmixtable.getSelectionModel().getSelectedItem() == null ? null : feedmixtable.getSelectionModel().getSelectedItem().getValue();
        

        if (selectedNode == null) {
            showAddFeedIngredientWarning("Select a feed mix row first.");
            return;
        }
        
        if (!(selectedNode instanceof FeedMix)) {
            showAddFeedIngredientWarning("Select a feed mix row first.");
            return;
        }
        if (model.ingredientList.isEmpty()) {
            showAddFeedIngredientWarning("No ingredients available. Add ingredients first.");
            return;
        }
        FeedMix selectedFeedMix = (FeedMix) selectedNode;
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
                return new FeedMixComponent(selectedFeedMix.feedMixName, ingredient.name(), ingredient.description(),  amount);
            } catch (NumberFormatException ex) {
                showFeedIngredientInputError("Amount must be a valid number.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(input -> {
            model.addFeedIngredient(selectedFeedMix, input);
            initializeFeedMixTreeTable();
        });
    }

    @FXML
    private void onDeleteFeedIngredient() {
        FeedMixComponent selectedFeedMixComponent = (FeedMixComponent) feedmixtable.getSelectionModel().getSelectedItem().getValue();
        String feedMixName = selectedFeedMixComponent.feedMixName();
        String ingredientName = selectedFeedMixComponent.name();
        model.removeFeedIngredient(feedMixName, ingredientName);
    }

    @FXML
    private void onSaveCosts() throws IOException {
        model.save();  
    }

    private StringConverter<Double> stringToAmountConverter() {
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

    private static String formatAmount(Double value) {
        return String.format("%.2f", value);
    } 


    private static double estimatedDoubleHeaderWidth(String headerText) {        
        Text textNode = new Text(headerText); 
        textNode.setFont(Font.getDefault()); // Uses the default 12px System font

        // Retrieve the width in pixels
        double widthInPixels = textNode.getLayoutBounds().getWidth();
        return widthInPixels*3;
    }
}
