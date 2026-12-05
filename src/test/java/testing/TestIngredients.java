package testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import feedcosts.Ingredient;

class TestIngredients {

	@Test
	void test() {
		List<Ingredient> ingredients = List.of(
				new Ingredient("Corn Meal (20%)" ,300.00),
				new Ingredient("Soybean Meal (48%)" ,392.00),
		new Ingredient("Corn Protein Meal (60%)" ,615.00),
		new Ingredient("Canola Meal (48%)" ,360.00));
		
	}

}
