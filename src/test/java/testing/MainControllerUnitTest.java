package testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Map;

import org.junit.jupiter.api.Test;

import feedcosts.FeedMix;
import feedcosts.MainController;
import javafx.scene.control.TreeItem;
import javafx.util.StringConverter;

class MainControllerUnitTest {

    @Test
    void helperRowClassificationAndResolvers() throws Exception {
        FeedMix parentMix = new FeedMix("MixA", Map.of("Corn20", 100.0));
        TreeItem<FeedMix> root = new TreeItem<>();
        TreeItem<FeedMix> mixNode = new TreeItem<>(parentMix);
        root.getChildren().add(mixNode);

        FeedMix ingredientMix = new FeedMix("Corn20", Map.of("Corn20", 100.0));
        TreeItem<FeedMix> ingredientNode = new TreeItem<>(ingredientMix);
        mixNode.getChildren().add(ingredientNode);

        assertTrue(invokeBoolean("isTopLevelMixRow", mixNode));
        assertFalse(invokeBoolean("isTopLevelMixRow", ingredientNode));

        assertTrue(invokeBoolean("isMixRow", mixNode));
        assertFalse(invokeBoolean("isMixRow", ingredientNode));

        assertTrue(invokeBoolean("isIngredientRow", ingredientNode));
        assertFalse(invokeBoolean("isIngredientRow", mixNode));

        assertEquals("Corn20", invokeString("ingredientShortName", ingredientNode));
        assertNull(invokeString("ingredientShortName", mixNode));

        assertEquals(100.0, invokeDouble("ingredientAmount", ingredientNode));
        assertNull(invokeDouble("ingredientAmount", mixNode));
    }

    @Test
    void formatHelpersAndPriceConverterWork() throws Exception {
        assertEquals("12.35", invokeFormat("formatAmount", 12.345));
        assertEquals("$12.35", invokeFormat("formatCurrency", 12.345));

        MainController controller = new MainController();
        Method converterMethod = MainController.class.getDeclaredMethod("stringToPriceConverter");
        converterMethod.setAccessible(true);
        @SuppressWarnings("unchecked")
        StringConverter<Object> converter = (StringConverter<Object>) converterMethod.invoke(controller);

        assertThrows(NullPointerException.class, () -> converter.toString(null));
        assertEquals("3.20", converter.toString(3.2));
        assertThrows(ClassCastException.class, () -> converter.toString((Object) "abc"));
        assertEquals(17.5, (Double) converter.fromString("17.5"));
    }

    private static boolean invokeBoolean(String methodName, TreeItem<FeedMix> item) throws Exception {
        Method method = MainController.class.getDeclaredMethod(methodName, TreeItem.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(null, item);
    }

    private static String invokeString(String methodName, TreeItem<FeedMix> item) throws Exception {
        Method method = MainController.class.getDeclaredMethod(methodName, TreeItem.class);
        method.setAccessible(true);
        return (String) method.invoke(null, item);
    }

    private static Double invokeDouble(String methodName, TreeItem<FeedMix> item) throws Exception {
        Method method = MainController.class.getDeclaredMethod(methodName, TreeItem.class);
        method.setAccessible(true);
        return (Double) method.invoke(null, item);
    }

    private static String invokeFormat(String methodName, Double value) throws Exception {
        Method method = MainController.class.getDeclaredMethod(methodName, Double.class);
        method.setAccessible(true);
        return (String) method.invoke(null, value);
    }
}
