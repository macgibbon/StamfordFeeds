package feedcosts;

public record FeedMixComponent(String feedMixName, String name, String description, double lbs)  implements MyTreeNode {
    
	@Override
	public String toString() {
		return lbs + " lbs of " + name + "(" + description + ")";
	}

}
