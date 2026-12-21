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
            setText(item.toString());
            setGraphic(null);
        }
      
    }
}
