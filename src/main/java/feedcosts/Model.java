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
	
	public void addFeedMix(String name, TreeSet<Ingredient> ingredients) {
		feedMixes.put(name, ingredients);
	}
	
	public void addIngredient(String name, Ingredient ingredient) {
		ingredients.put(name, ingredient);
	}
	
	public TreeSet<Ingredient> getFeedMix(String name) {
		return feedMixes.get(name);
	}
	
	public Ingredient getIngredient(String name) {
		return ingredients.get(name);
	}
	
	public TreeMap<String, TreeSet<Ingredient>> getFeedMixes() {
		return feedMixes;
	}
	
	public TreeMap<String, Ingredient> getIngredients() {
		return ingredients;
	}
	
	public void clearFeedMixes() {
		feedMixes.clear();
	}
	
	public void clearIngredients() {
		ingredients.clear();
	}
	
	public void clearAll() {
		clearFeedMixes();
		clearIngredients();
	}
	
	public void removeFeedMix(String name) {
		feedMixes.remove(name);
	}
	
	public void removeIngredient(String name) {
		ingredients.remove(name);
	}
	
	public void removeAllFeedMixes() {
		feedMixes.clear();
	}
	
	public void removeAllIngredients() {
		ingredients.clear();
	}
	
	
}
