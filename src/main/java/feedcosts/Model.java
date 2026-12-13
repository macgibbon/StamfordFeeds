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

	public void putFeedMix(FeedMix feedMix) {
		feedMixes.put(feedMix.getFeedMixName(), feedMix);		
	}

	public void addFeedIngredient(FeedMix selectedFeedMix, FeedMixComponent feedMixComponent) {
		selectedFeedMix.getIngredients().put(feedMixComponent.ingredient().ingredient(), feedMixComponent.lbs());		
	}	
	
}
