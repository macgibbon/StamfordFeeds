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

    public FeedMix() {
        super();
    }
}
