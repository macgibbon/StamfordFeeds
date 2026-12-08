package feedcosts;

import java.io.File;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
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
		
	}

	public void setCurrentDefaults(File currentDefaults) {
		// TODO Auto-generated method stub
		
	}

	public void initializeIngredientsTable() {
		List<Ingredient> ingredients = List.of(
				new Ingredient("Corn20","Corn Meal (20%)" ,300.00),
				new Ingredient("SOY48","Soybean Meal (48%)" ,392.00),
				new Ingredient("CornP60","Corn Protein Meal (60%)" ,615.00),
				new Ingredient("Oats", "Rolled Oats",500.0),
				new Ingredient("Canola","Canola Meal (48%)" ,360.00));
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
 //   TableColumn<Ingredient, ?> symbolColumn = ingredientstable.getColumns().get(1);
 //   symbolColumn.setPrefWidth(200.0);
    ingredientstable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
	}
	
	public void initializeFeedMixes() {
		List<FeedMix> feedMixes = List.of( 
			new FeedMix("lowDairyMix", Map.of("Corn20",500.0, "Oats",300.0,"SOY48",100.0)),
			new FeedMix("MidDairyMix", Map.of("Corn20",500.0, "Oats",300.0,"SOY48",200.0)),
			new FeedMix("HighDairyMix",Map.of("Corn20",400.0, "Oats",100.0,"SOY48",100.0,"CornP60",200.0))
			);
	}
}
