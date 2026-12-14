package feedcosts;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

public class IngredientTableCell extends TableCell<Ingredient, Object> {

	
	public IngredientTableCell(TableColumn<Ingredient, Object> tc) {
		super();
	}
	
	@Override
	 protected void updateItem(Object item, boolean empty) {
        super.updateItem(item, empty);        
        if (empty | item == null) {
            setText(null);
            setGraphic(null);
        } else {
            String text = switch (item) {
                case Number d -> { 
                    yield String.format("%.2f", d);
                }
                 default -> {
                     yield item.toString();
                 }
            };
            setText(text);
            setGraphic(null);
        }
      
    }
}
