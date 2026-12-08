package feedcosts;

import java.lang.reflect.RecordComponent;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TableColumn.CellDataFeatures;

public class Utility {



    public static ObservableValue<Object> reflectiveAccessor(RecordComponent field, CellDataFeatures<?, Object> data) {
        try {
            Object value = field.getAccessor().invoke(data.getValue());
            return new SimpleObjectProperty<>(value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

  

}
