package feedcosts;


import java.util.TreeMap;

public class Model {
	
	private static Model instance = new Model();

	public static Model getInstance() {
		return instance;
	}
	
	public TreeMap<String, FeedMix> feedMixes = new TreeMap<>();
	public TreeMap<String,Ingredient> ingredients = new TreeMap<>();	
	
	private Model() {
		super();
	}	
	
	// crude methods for feed mixes 	
	public void createFeedMix( FeedMix feedMix) {
		feedMixes.put(feedMix.feedMixName, feedMix);
	}
	
	public FeedMix readFeedMix(String feedName) {
		return feedMixes.get(feedName);
	}
	
	public void updateFeedMix(FeedMix feedMix) {
		feedMixes.put(feedMix.feedMixName, feedMix);
	}
	
	public void deleteFeedMix(FeedMix feedMix) {
		feedMixes.remove(feedMix.feedMixName);
	}	
	
	public Ingredient getIngredient(String name) {
		return ingredients.get(name);
	}
	
	
	

	
}
