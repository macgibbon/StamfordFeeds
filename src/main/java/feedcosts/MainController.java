package feedcosts;

import static feedcosts.Alerts.showFeedIngredientInputError;
import static feedcosts.Alerts.showFeedMixInputError;
import static feedcosts.Alerts.showInputError;

import java.awt.EventQueue;
import java.awt.print.PrinterAbortException;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.printing.PDFPageable;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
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
        if (treeItem == null ) {
            return false;
        }
        return treeItem.getValue() instanceof FeedMix;
    }
    
    private boolean isFeedMixComponentRow(TreeItem<MyTreeNode> treeItem) {
        if (treeItem == null ) {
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
                    setText(empty | item == null ? "" : item);
                }
            });
           
        }
        TreeTableColumn<MyTreeNode, String> amountColumn = new TreeTableColumn<>("Ingredient Amount");
        amountColumn.setEditable(true);
        amountColumn.setCellFactory((data) -> new TextFieldTreeTableCell<>(new DefaultStringConverter()));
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
            FeedMixComponent component = (FeedMixComponent) event.getRowValue().getValue();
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
                            .filter(treeItem -> treeItem.getValue() instanceof FeedMix) 
                            .filter(treeItem -> ((FeedMix)treeItem.getValue()).feedMixName.equals(feedMixNameToExpand))
                            .findFirst()
                            .ifPresent(treeItem -> treeItem.setExpanded(true));
                    });
                    feedmixtable.getSelectionModel().select(selectedRow, feedmixtable.getColumns().get(selectedColumn));
                } catch (NumberFormatException e) {
                    feedmixtable.refresh(); // Reverts visual text on invalid number
                }
        });
        
        feedmixtable.getColumns().addAll(feedMixNameColumn, costColumn, shortNameColumn, ingredientColumn, amountColumn, ingredientCostColumn, emptyColumn); 
        
        feedmixtable.rootProperty().bind(model.root);
        feedmixtable.setShowRoot(false);
        feedmixtable.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private String getStringValueForCell(MyTreeNode node, String header) {
        String  cellValue = switch (node) {
        
            case FeedMix feedMix -> switch (header) {
                case "Feed Mix Name" -> feedMix.feedMixName;
                case "Feed Mix Cost" -> formatAmount(getTotalCost(feedMix));
            default -> "";
   
            };
            case FeedMixComponent feedMixComponent -> switch (header) {
                case "Ingredient Name" -> feedMixComponent.name();
                case "Ingredient Description" ->  feedMixComponent.description() ;
                case "Ingredient Cost" -> {
                    Ingredient ingredient = model.getIngredient(feedMixComponent.name());
                    double cost = (ingredient.pricePerTon() / POUNDS_PER_TON) * feedMixComponent.lbs();
                    yield formatAmount(cost);
                }
            default -> "";
              
            };
          
        };
        return cellValue;
    }


    private Double getTotalCost(FeedMix feedMix) {
        double totalCost = feedMix.getIngredients().entrySet().stream()
            .mapToDouble(entry -> {
                String ingredientName = entry.getKey();
                double amount = entry.getValue();
                Ingredient ingredient = model.getIngredient(ingredientName);
                return (ingredient.pricePerTon() / POUNDS_PER_TON) * amount;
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
        applyDialogStyles(dialog);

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
        grid.getColumnConstraints().addAll(new ColumnConstraints(), new ColumnConstraints());
        grid.getColumnConstraints().get(1).setHgrow(Priority.ALWAYS);
        ingredientField.setMaxWidth(Double.MAX_VALUE);
        descriptionField.setMaxWidth(Double.MAX_VALUE);
        pricePerTonField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(ingredientField, Priority.ALWAYS);
        GridPane.setHgrow(descriptionField, Priority.ALWAYS);
        GridPane.setHgrow(pricePerTonField, Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String ingredientName = ingredientField.getText().trim();
            String description = descriptionField.getText().trim();
            String priceText = pricePerTonField.getText().trim();

            if (ingredientName.isEmpty() | description.isEmpty() | priceText.isEmpty()) {
                showInputError("All fields are required.");
                event.consume();
                return;
            }
            try {
                Double.parseDouble(priceText);
            } catch (NumberFormatException ex) {
                showInputError("Price / Ton must be a valid number.");
                event.consume();
            }
        });

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            String ingredientName = ingredientField.getText().trim();
            String description = descriptionField.getText().trim();
            double pricePerTon = Double.parseDouble(pricePerTonField.getText().trim());
            return new Ingredient(ingredientName, description, pricePerTon);
        });
        Platform.runLater(ingredientField::requestFocus);
        dialog.showAndWait().ifPresent(ingredient -> {
            model.putIngredient(ingredient.name(), ingredient);

        });
    }

    @FXML
    private void onDeleteIngredient() {
        Ingredient selectedIngredient = ingredientstable.getSelectionModel().getSelectedItem();
        String ingredientName = selectedIngredient.name();
        if (model.isIngredientUsed(ingredientName)) {
            showInputError("Cannot delete ingredient. It is used in one or more feed mixes.");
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
        applyDialogStyles(dialog);

        TextField feedMixNameField = new TextField();
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Feed Mix Name"), 0, 0);
        grid.add(feedMixNameField, 1, 0);
        grid.getColumnConstraints().addAll(new ColumnConstraints(), new ColumnConstraints());
        grid.getColumnConstraints().get(1).setHgrow(Priority.ALWAYS);
        feedMixNameField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(feedMixNameField, Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String feedMixName = feedMixNameField.getText().trim();
            if (feedMixName.isEmpty()) {
                showFeedMixInputError("Feed mix name is required.");
                event.consume();
            } else if (model.containsFeedMix(feedMixName)) {
                showFeedMixInputError("Feed mix name already exists.");
                event.consume();
            }
        });

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            return new FeedMix(feedMixNameField.getText().trim(), Map.of());
        });
        Platform.runLater(feedMixNameField::requestFocus);
        dialog.showAndWait().ifPresent(feedMix -> {
            model.putFeedMix(feedMix);
            initializeFeedMixTreeTable();
        });
    }

    @FXML
    private void onDeleteFeedMix() {
      FeedMix selectedFeedMix=  (FeedMix) feedmixtable.getSelectionModel().getSelectedItem().getValue();
      model.removeFeedMix(selectedFeedMix.feedMixName);     
    }

    @FXML
    private void onAddFeedIngredient() {
        FeedMix selectedFeedMix=  (FeedMix) feedmixtable.getSelectionModel().getSelectedItem().getValue();
        Dialog<FeedMixComponent> dialog = new Dialog<>();
        dialog.setTitle("Add Feed Ingredient");
        dialog.setHeaderText("Add ingredient to " + selectedFeedMix.feedMixName);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        applyDialogStyles(dialog);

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
        grid.getColumnConstraints().addAll(new ColumnConstraints(), new ColumnConstraints());
        grid.getColumnConstraints().get(1).setHgrow(Priority.ALWAYS);
        ingredientSelector.setMaxWidth(Double.MAX_VALUE);
        amountField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(ingredientSelector, Priority.ALWAYS);
        GridPane.setHgrow(amountField, Priority.ALWAYS);
        dialog.getDialogPane().setContent(grid);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String amountText = amountField.getText().trim();
            if (amountText.isEmpty()) {
                showFeedIngredientInputError("Amount is required.");
                event.consume();
                return;
            }
            try {
                double amount = Double.parseDouble(amountText);
                if (amount <= 0.0) {
                    showFeedIngredientInputError("Amount must be greater than zero.");
                    event.consume();
                }
            } catch (NumberFormatException ex) {
                showFeedIngredientInputError("Amount must be a valid number.");
                event.consume();
            }
        });

        dialog.setResultConverter(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return null;
            }
            Ingredient ingredient = ingredientSelector.getValue();
            double amount = Double.parseDouble(amountField.getText().trim());
            return new FeedMixComponent(selectedFeedMix.feedMixName, ingredient.name(), ingredient.description(), amount);
        });
        Platform.runLater(ingredientSelector::requestFocus);
        dialog.showAndWait().ifPresent(input -> {
            String selectedFeedMixName = selectedFeedMix.feedMixName;
            model.addFeedIngredient(selectedFeedMix, input);
            initializeFeedMixTreeTable();
            selectAndExpandFeedMix(selectedFeedMixName);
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
    public void onSaveCosts() {    
    	model.save(); 
    }
    
    @FXML
	public void onBrowseData() throws IOException {
		java.awt.Desktop.getDesktop().open(Model.APP_DATA_DIR.toFile());
	}

	@FXML
    public void onPrint() throws Exception {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String filename = String.format("MixSheet%s.pdf", formatter.format(LocalDateTime.now()));
        File reportDir = new File(Model.APP_DATA_DIR.toFile(), "reports");
        reportDir.mkdirs();
        File outFile = new File(reportDir, filename);
        FeedSheet feedSheet = new FeedSheet();
        feedSheet.write(outFile, ingredientstable, feedmixtable);
        EventQueue.invokeLater(() -> {
            try {
                printPdfFile(outFile);
            } catch (IOException | PrinterException e) {
                throw new RuntimeException("Error printing PDF file: " + e.getMessage(), e);
            }
        });        
    }

    private void printPdfFile(File outFile) throws IOException, PrinterException {
        PDDocument document = Loader.loadPDF(outFile);
        try {
            // Create a PrinterJob
            PrinterJob job = PrinterJob.getPrinterJob();
            // Set the PDF document as the printable object
            job.setPageable(new PDFPageable(document));
            if (job.printDialog()) {
                job.print();
            }
            // Close the document
        }  finally {
            document.close();
        }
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

    private static void applyDialogStyles(Dialog<?> dialog) {
        URL cssUrl = MainController.class.getResource("/feedcosts/styles.css");
        dialog.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
    }

    private void selectAndExpandFeedMix(String feedMixName) {
        TreeItem<MyTreeNode> root = feedmixtable.getRoot();
        root.getChildren().stream()
            .filter(treeItem -> treeItem.getValue() instanceof FeedMix)
            .filter(treeItem -> ((FeedMix) treeItem.getValue()).feedMixName.equals(feedMixName)).findFirst()
            .ifPresent(treeItem -> {
                    treeItem.setExpanded(true);
                    int row = feedmixtable.getRow(treeItem);

                    feedmixtable.getSelectionModel().clearSelection();
                    feedmixtable.getSelectionModel().select(row);
                    feedmixtable.scrollTo(row);
            });
    }

    private static double estimatedDoubleHeaderWidth(String headerText) {        
        Text textNode = new Text(headerText); 
        textNode.setFont(Font.getDefault()); // Uses the default 12px System font

        // Retrieve the width in pixels
        double widthInPixels = textNode.getLayoutBounds().getWidth();
        return widthInPixels*3;
    }
}