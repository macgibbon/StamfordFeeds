package feedcosts;

public record FeedMixComponent(String ingredientName, double lbs)  implements MyTreeNode {
	@Override
	public String toString() {
		return lbs + " lbs of " + ingredientName();
	}

}
