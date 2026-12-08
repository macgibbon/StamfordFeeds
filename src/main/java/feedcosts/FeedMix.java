package feedcosts;

import java.util.Map;
import java.util.TreeMap;

public class FeedMix {
	String feedMixName;
	TreeMap<String, Double> ingredients = new TreeMap<>();	
	
	public FeedMix(String feedMixName, Map<String, Double> ingredients) {
		this.feedMixName = feedMixName;
		this.ingredients = new TreeMap<String, Double>(ingredients);
	}
}
