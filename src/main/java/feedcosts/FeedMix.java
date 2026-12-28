package feedcosts;

import java.util.Map;
import java.util.TreeMap;

public final class FeedMix implements MyTreeNode{
	public String getFeedMixName() {
		return feedMixName;
	}

	public TreeMap<String, Double> getIngredients() {
		return ingredients;
	}

	String feedMixName;
	TreeMap<String, Double> ingredients = new TreeMap<>();	
	
	public FeedMix(String feedMixName, Map<String, Double> ingredients) {
		this.feedMixName = feedMixName;
		this.ingredients = new TreeMap<String, Double>(ingredients);
	}

	public double calculateTotalCost(Model model, double poundsPerTon) {
		return ingredients.entrySet().stream()
				.mapToDouble(entry -> {
					Ingredient ingredient = model.getIngredient(entry.getKey());
					return (ingredient.pricePerTon() / poundsPerTon) * entry.getValue();
				})
				.sum();
	}

    public FeedMix() {
        super();
    }
}
