package feedcosts;

import java.io.File;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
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
import static feedcosts.Utility.*;

public class MainController implements Initializable {
	
	@FXML
	TreeTableView<FeedMix> feedmixtable;

	@FXML
	TableView<Ingredient> ingredientstable;
	
	Model model = Model.getInstance();
	
	@Override
	public void initialize(URL location, ResourceBundle resources) {
		initializeIngredientsTable();
		initializeFeedMixes();
		
	}

	public void setCurrentDefaults(File currentDefaults) {
		// TODO Auto-generated method stub
		
	}

	public void initializeIngredientsTable() {
		List<Ingredient> ingredients = List.of(new Ingredient("Corn20", "Corn Meal (20%)", 300.00),
				new Ingredient("SOY48", "Soybean Meal (48%)", 392.00),
				new Ingredient("CornP60", "Corn Protein Meal (60%)", 615.00),
				new Ingredient("Oats", "Rolled Oats", 500.0), new Ingredient("Canola", "Canola Meal (48%)", 360.00));
		
		
		ingredientstable.setItems(FXCollections.observableArrayList(ingredients));
		ingredientstable.getColumns().clear();
		Arrays.stream(Ingredient.class.getRecordComponents()) // Skip the first field (account id)
				.forEach(field -> {
					String name = field.getName().substring(0, 1).toUpperCase() + field.getName().substring(1);
					TableColumn<Ingredient, Object> col = new TableColumn<>(name);
					col.setCellFactory((data) -> new IngredientTableCell(data));
					col.setCellValueFactory(data -> reflectiveAccessor(field, data));
					ingredientstable.getColumns().add(col);
				});
		// TableColumn<Ingredient, ?> symbolColumn =
		// ingredientstable.getColumns().get(1);
		// symbolColumn.setPrefWidth(200.0);
		ingredientstable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
	}
	
	public void initializeFeedMixes() {
		List<FeedMix> feedMixes = List.of( 
			new FeedMix("lowDairyMix", Map.of("Corn20",1500.0, "Oats",400.0,"SOY48",100.0)),
			new FeedMix("MidDairyMix", Map.of("Corn20",1500.0, "Oats",300.0,"SOY48",200.0)),
			new FeedMix("HighDairyMix",Map.of("Corn20",1400.0, "Oats",200.0,"SOY48",300.0,"CornP60",200.0))
			);
		Map<String, Double> ingredientPriceByShortName = ingredientstable.getItems().stream()
				.collect(Collectors.toMap(Ingredient::shortName, Ingredient::pricePerTon, (a, b) -> b));
		Map<String, String> ingredientDescriptionByShortName = ingredientstable.getItems().stream()
				.collect(Collectors.toMap(Ingredient::shortName, Ingredient::description, (a, b) -> b));

		feedmixtable.getColumns().clear();
		TreeTableColumn<FeedMix, String> feedMixNameColumn = new TreeTableColumn<>("Feed Mix");
		feedMixNameColumn.setPrefWidth(230);
		feedMixNameColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || data.getValue().isLeaf()) {
				return new SimpleStringProperty("");
			}
			return new SimpleStringProperty(value.feedMixName);
		});

		TreeTableColumn<FeedMix, String> shortNameColumn = new TreeTableColumn<>("Short Name");
		shortNameColumn.setPrefWidth(90);
		shortNameColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || value.ingredients == null || value.ingredients.isEmpty() || !data.getValue().isLeaf()) {
				return new SimpleStringProperty("");
			}
			return new SimpleStringProperty(value.ingredients.firstKey());
		});

		TreeTableColumn<FeedMix, String> ingredientColumn = new TreeTableColumn<>("Ingredient");
		ingredientColumn.setPrefWidth(270);
		ingredientColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || value.ingredients == null || value.ingredients.isEmpty() || !data.getValue().isLeaf()) {
				return new SimpleStringProperty("");
			}
			String ingredientName = value.ingredients.firstKey();
			String description = ingredientDescriptionByShortName.get(ingredientName);
			return new SimpleStringProperty(description == null ? "" : description);
		});

		TreeTableColumn<FeedMix, Double> amountColumn = new TreeTableColumn<>("Amount");
		amountColumn.setMinWidth(70);
		amountColumn.setPrefWidth(90);
		amountColumn.setMaxWidth(110);
		amountColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || value.ingredients == null || value.ingredients.isEmpty() || !data.getValue().isLeaf()) {
				return new SimpleObjectProperty<>(null);
			}
			Double amount = value.ingredients.values().iterator().next();
			return new SimpleObjectProperty<>(amount);
		});
		amountColumn.setCellFactory(col -> new TreeTableCell<>() {
			@Override
			protected void updateItem(Double item, boolean empty) {
				super.updateItem(item, empty);
				setAlignment(Pos.CENTER_RIGHT);
				setText(empty || item == null ? "" : String.format("%.2f", item));
			}
		});

		TreeTableColumn<FeedMix, Double> ingredientCostColumn = new TreeTableColumn<>("Contribution Cost ($/ton)");
		ingredientCostColumn.setMinWidth(110);
		ingredientCostColumn.setPrefWidth(130);
		ingredientCostColumn.setMaxWidth(160);
		ingredientCostColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || value.ingredients == null || value.ingredients.isEmpty() || !data.getValue().isLeaf()) {
				return new SimpleObjectProperty<>(null);
			}
			String ingredientName = value.ingredients.firstKey();
			Double amount = value.ingredients.get(ingredientName);
			Double pricePerTon = ingredientPriceByShortName.get(ingredientName);
			if (amount == null || pricePerTon == null) {
				return new SimpleObjectProperty<>(null);
			}
			return new SimpleObjectProperty<>((pricePerTon * amount) / 2000.0);
		});
		ingredientCostColumn.setCellFactory(col -> new TreeTableCell<>() {
			@Override
			protected void updateItem(Double item, boolean empty) {
				super.updateItem(item, empty);
				setAlignment(Pos.CENTER_RIGHT);
				setText(empty || item == null ? "" : String.format("$%.2f", item));
			}
		});

		TreeTableColumn<FeedMix, Double> costColumn = new TreeTableColumn<>("Cost");
		costColumn.setMinWidth(85);
		costColumn.setPrefWidth(100);
		costColumn.setMaxWidth(130);
		costColumn.setCellValueFactory(data -> {
			FeedMix value = data.getValue().getValue();
			if (value == null || value.ingredients == null || value.ingredients.isEmpty() || data.getValue().isLeaf()) {
				return new SimpleObjectProperty<>(null);
			}
			double totalContributionCostPerTon = value.ingredients.entrySet().stream()
					.mapToDouble(entry -> {
						Double pricePerTon = ingredientPriceByShortName.get(entry.getKey());
						if (pricePerTon == null || entry.getValue() == null) {
							return 0.0;
						}
						return (pricePerTon * entry.getValue()) / 2000.0;
					}).sum();
			return new SimpleObjectProperty<>(totalContributionCostPerTon);
		});
		costColumn.setCellFactory(col -> new TreeTableCell<>() {
			@Override
			protected void updateItem(Double item, boolean empty) {
				super.updateItem(item, empty);
				setAlignment(Pos.CENTER_RIGHT);
				setText(empty || item == null ? "" : String.format("%.2f", item));
			}
		});

		TreeTableColumn<FeedMix, String> emptyColumn = new TreeTableColumn<>("");
		emptyColumn.setMinWidth(0);
		emptyColumn.setPrefWidth(1);
		emptyColumn.setMaxWidth(Double.MAX_VALUE);
		emptyColumn.setSortable(false);
		emptyColumn.setCellValueFactory(data -> new SimpleStringProperty(""));

		feedmixtable.getColumns().addAll(feedMixNameColumn, shortNameColumn, ingredientColumn, amountColumn,
				ingredientCostColumn, costColumn, emptyColumn);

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
}
