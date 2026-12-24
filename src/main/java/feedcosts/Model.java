package feedcosts;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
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

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.scene.control.TreeItem;

public class Model {    
 
    private static final Path APP_DATA_DIR = Path.of(System.getProperty("user.home"), ".feedcosts");
    private static Path FEED_COSTS_FILE = APP_DATA_DIR.resolve("feedcost.json");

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
    public transient SimpleObjectProperty<TreeItem<MyTreeNode>> root = new SimpleObjectProperty<>();
    public transient SimpleBooleanProperty isDirty = new SimpleBooleanProperty(false);
    
    private Model() {
        super();
    }

    public void addFeedIngredient(FeedMix selectedFeedMix, FeedMixComponent feedMixComponent) {
        selectedFeedMix.getIngredients().put(feedMixComponent.name(), feedMixComponent.lbs());
        feedMixes.get(selectedFeedMix.getFeedMixName()).getIngredients().put(feedMixComponent.name(), feedMixComponent.lbs());
        refreshFeedMixes();
        isDirty.set(true);
    }

    public TreeMap<String, FeedMix> getFeedMixes() {
        return feedMixes;
    }

    public TreeMap<String, Ingredient> getIngredients() {
        return ingredients;
    }
    public void putFeedMix(FeedMix feedMix) {
        feedMixes.put(feedMix.getFeedMixName(), feedMix);
        refreshFeedMixes();
        isDirty.set(true);
    }

    public void save() {
        saveToFile(FEED_COSTS_FILE.toFile());
    }

    private void saveToFile(File file) {
        JsonWriter writer;
        try {
            writer = new JsonWriter(new BufferedWriter(new FileWriter(file)));
            writer.setIndent("  "); // Set indentation for pretty printing
            writer.setFormattingStyle(FormattingStyle.PRETTY); // Set formatting style to pretty
            try {
                GSON.toJson(this, this.getClass(), writer);
            } finally {
                writer.close();
            }
            isDirty.set(false);
        } catch (IOException e) {
          throw new RuntimeException("Error saving model to file: " + FEED_COSTS_FILE, e);
        }
    }

    public void setFeedMixes(TreeMap<String, FeedMix> feedMixes) {
        this.feedMixes = feedMixes;
        refreshFeedMixes();
        isDirty.set(true);;
    }

	private void refreshFeedMixes() {
		TreeItem<MyTreeNode> newroot = new TreeItem<>(null);
        this.feedMixes.values().forEach(feedMix -> {
            TreeItem<MyTreeNode> mixNode = new TreeItem<>(feedMix);
            
            newroot.getChildren().add(mixNode);
            String feedMixName = feedMix.feedMixName;
            feedMix.ingredients.forEach((name, amount) -> {
                String description = getDescription(name);
                FeedMixComponent fcm = new  FeedMixComponent(feedMixName,name, description, amount);
                mixNode.getChildren().add(new TreeItem<MyTreeNode>(fcm));
            });            
        });
        root.set(newroot);
	}
    
    public void setIngredients(TreeMap<String, Ingredient> ingredients) {
        this.ingredients = ingredients;
        this.ingredientList.setAll(ingredients.values());
        refreshFeedMixes();
        isDirty.set(true);
    }

	public void putIngredient(String ingredient, Ingredient updatedIngredient) {
		this.ingredients.put(ingredient, updatedIngredient);
		this.ingredientList.setAll(ingredients.values());
		refreshFeedMixes();
		isDirty.set(true);
	}

	public void removeIngredient(String ingredient) {
		this.ingredients.remove(ingredient);
		this.ingredientList.setAll(ingredients.values());
		refreshFeedMixes();
		isDirty.set(true);
	}

	public String getDescription(String ingredientName) {
		return getIngredient(ingredientName).description();
	}
	
	public Ingredient getIngredient(String string) {
		Ingredient ingredient = ingredients.get(string);
		if (ingredient == null) {
            throw new RuntimeException("Ingredient not found: " + string);
        }
		return ingredient;
	}

	public boolean containsFeedMix(String feedMixName) {
		return feedMixes.containsKey(feedMixName);
	}

	public void removeFeedMix(String feedMixName) {
		feedMixes.remove(feedMixName);		
		refreshFeedMixes();
		 isDirty.set(true);
	}

    public void setDirty(boolean b) {
        isDirty.set(b);       
    }

    public void updateFeedIngredientAmount(String feedMixName, String ingredientName, double newLbs) {
        FeedMix feedMix = feedMixes.get(feedMixName);
        feedMix.getIngredients().put(ingredientName, newLbs);
        refreshFeedMixes();
        isDirty.set(true);
    }

    public void removeFeedIngredient(String feedMixName, String ingredientName) {
        FeedMix feedMix = feedMixes.get(feedMixName);
        feedMix.getIngredients().remove(ingredientName);
        refreshFeedMixes();
        isDirty.set(true);
    }
    
    public boolean isIngredientUsed(String ingredientName) {
        return feedMixes.values().stream()
                .anyMatch(feedMix -> feedMix.getIngredients().containsKey(ingredientName));
    }

}
