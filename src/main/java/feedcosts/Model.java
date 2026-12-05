package feedcosts;


import java.util.TreeMap;
import java.util.TreeSet;

public class Model {
	
	private static Model instance = new Model();

	public static Model getInstance() {
		return instance;
	}
	
	public TreeMap<String, TreeSet<Ingredient>> feedMixes = new TreeMap<>();
	public TreeMap<String,Ingredient> ingredients = new TreeMap<>();	
	
	private Model() {
		super();
	}	
	
	// crude methods for feed mixes 	
	public void createFeedMix(String feedName, TreeSet<Ingredient> ingredients) {
		feedMixes.put(feedName, ingredients);
	}
	
	public TreeSet<Ingredient> readFeedMix(String feedName) {
		return feedMixes.get(feedName);
	}
	
	public void updateFeedMix(String feedName, TreeSet<Ingredient> ingredients) {
		feedMixes.put(feedName, ingredients);
	}
	
	public void deleteFeedMix(String feedName) {
		feedMixes.remove(feedName);
	}	
	
	public Ingredient getIngredient(String name) {
		return ingredients.get(name);
	}
	
	public TreeSet<Ingredient> getFeedMix(String name) {
		return feedMixes.get(name);
	}
	

	
}
