package feedcosts;

public record Ingredient(String name, String description, double pricePerTon) {

    @Override
    public String toString() {
        return  name + " (" +  description + ") @ " + pricePerTon + "per ton";
    }};