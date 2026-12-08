package feedcosts;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

public class IngredientTableCell extends TableCell<Ingredient, Object> {

	
	public IngredientTableCell(TableColumn<Ingredient, Object> tc) {
		super();
		// TODO Auto-generated constructor stub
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
              //      setAlignment(Pos.CENTER_RIGHT); 
                    yield String.format("%.2f", d);
                }
                 default -> {
                //     pseudoClassStateChanged(HI_LITE_COLUMN_PSEUDO_CLASS, true);                    
                 //    setAlignment(Pos.CENTER_LEFT); 
                     yield item.toString();
                 }
            };
            setText(text);
            setGraphic(null);
        }
      
    }
}
