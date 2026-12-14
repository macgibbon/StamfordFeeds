package feedcosts;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.TreeMap;

import com.google.gson.FormattingStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

public class Model {

    
 
    private static final Gson GSON = new GsonBuilder().setFormattingStyle(FormattingStyle.PRETTY).create();
    private static final Path APP_DATA_DIR = Path.of(System.getProperty("user.home"), ".feedcosts");

    private static final Path FEED_COSTS_FILE = APP_DATA_DIR.resolve("feedcost.json");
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

    
    private Model() {
        super();
        // TODO Auto-generated constructor stub
    }

    public void setFeedMixes(TreeMap<String, FeedMix> feedMixes) {
        this.feedMixes = feedMixes;
    }



    public void setIngredients(TreeMap<String, Ingredient> ingredients) {
        this.ingredients = ingredients;
    }



    public TreeMap<String, FeedMix> getFeedMixes() {
        return feedMixes;
    }



    public TreeMap<String, Ingredient> getIngredients() {
        return ingredients;
    }

    public TreeMap<String, FeedMix> feedMixes = new TreeMap<>();
    public TreeMap<String, Ingredient> ingredients = new TreeMap<>();


    public void putFeedMix(FeedMix feedMix) {
        feedMixes.put(feedMix.getFeedMixName(), feedMix);
    }

    public void addFeedIngredient(FeedMix selectedFeedMix, FeedMixComponent feedMixComponent) {
        selectedFeedMix.getIngredients().put(feedMixComponent.ingredient().ingredient(), feedMixComponent.lbs());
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
    

}
