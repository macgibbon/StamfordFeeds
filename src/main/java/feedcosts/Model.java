package feedcosts;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.FormattingStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.scene.control.TreeItem;

public class Model {    
 
    private static final Path APP_DATA_DIR = Path.of(System.getProperty("user.home"), ".feedcosts");
    private static final Path FEED_COSTS_FILE = APP_DATA_DIR.resolve("feedcost.json");

    private static final Gson GSON = new GsonBuilder().setFormattingStyle(FormattingStyle.PRETTY).create();
    private static Model instance = new Model();
    
    public static Model getInstance() {
        return instance;
    }

    public static Model loadFromDisk() {
        try {
        JsonReader reader = new JsonReader(new BufferedReader(new FileReader(FEED_COSTS_FILE.toFile())));
        try {
            Object modelRead = GSON.fromJson(reader, Model.class);
            return (Model) modelRead;
        } finally {
            reader.close();
        }
        }
        catch(IOException e) {
            throw new RuntimeException("Error reading model from file: " + FEED_COSTS_FILE, e);
        }
    }
    
    private TreeMap<String, FeedMix> feedMixes = new TreeMap<>();
    private TreeMap<String, Ingredient> ingredients = new TreeMap<>();
    public transient ObservableList<Ingredient> ingredientList = javafx.collections.FXCollections.observableArrayList();
    public transient SimpleObjectProperty<TreeItem<FeedMix>> root = new SimpleObjectProperty<>();

    private Model() {
        super();
    }

    public void addFeedIngredient(FeedMix selectedFeedMix, FeedMixComponent feedMixComponent) {
        selectedFeedMix.getIngredients().put(feedMixComponent.ingredient().ingredient(), feedMixComponent.lbs());
    }

    public TreeMap<String, FeedMix> getFeedMixes() {
        return feedMixes;
    }

    public TreeMap<String, Ingredient> getIngredients() {
        return ingredients;
    }
    public void putFeedMix(FeedMix feedMix) {
        feedMixes.put(feedMix.getFeedMixName(), feedMix);
    }

    public void save() throws IOException {
        JsonWriter writer = new JsonWriter(new BufferedWriter(new FileWriter(FEED_COSTS_FILE.toFile())));
        writer.setIndent("  "); // Set indentation for pretty printing
        writer.setFormattingStyle(FormattingStyle.PRETTY); // Set formatting style to pretty
        try {
              GSON.toJson(this, this.getClass(), writer);
        } finally {
            writer.close();
        }
    }

    public void setFeedMixes(TreeMap<String, FeedMix> feedMixes) {
        this.feedMixes = feedMixes;
        refreshFeedMixes();
    }

	private void refreshFeedMixes() {
		TreeItem<FeedMix> newroot = new TreeItem<>();
        this.feedMixes.values().forEach(feedMix -> {
            TreeItem<FeedMix> mixNode = new TreeItem<>(feedMix);
            feedMix.ingredients.forEach((ingredientName, amount) -> {
                FeedMix ingredientNode = new FeedMix(ingredientName, Map.of(ingredientName, amount));
                mixNode.getChildren().add(new TreeItem<>(ingredientNode));
            });
            newroot.getChildren().add(mixNode);
        });
        root.set(newroot);
	}
    
    public void setIngredients(TreeMap<String, Ingredient> ingredients) {
        this.ingredients = ingredients;
        this.ingredientList.setAll(ingredients.values());
        refreshFeedMixes();
    }

	public void put(String ingredient, Ingredient updatedIngredient) {
		this.ingredients.put(ingredient, updatedIngredient);
		this.ingredientList.setAll(ingredients.values());
		refreshFeedMixes();
	}

	public void remove(String ingredient) {
		this.ingredients.remove(ingredient);
		this.ingredientList.setAll(ingredients.values());
		refreshFeedMixes();
	}

	public Double getPriceTon(String ingredientName) {
		return ingredients.get(ingredientName).pricePerTon();
	}

	public String getDescription(String ingredientName) {
		return ingredients.get(ingredientName).description();
	}

	public void clearIngredients() {
		ingredients.clear();
		this.ingredientList.setAll(ingredients.values());
		refreshFeedMixes();
	}

	public Ingredient getIngredient(String string) {
		return ingredients.get(string);
	}

	public boolean containsFeedMix(String feedMixName) {
		return feedMixes.containsKey(feedMixName);
	}

	public void removeFeedMix(String feedMixName) {
		feedMixes.remove(feedMixName);		
		refreshFeedMixes();
	}

}
