package feedcosts;

import javafx.scene.control.TreeItem;

public class FeedMixComponentTreeItem extends TreeItem<FeedMixComponent> {
    private FeedMixComponent feedMixComponent;

    public FeedMixComponentTreeItem(FeedMixComponent feedMixComponent) {
        super(feedMixComponent);
        this.feedMixComponent = feedMixComponent;
    }

    public FeedMixComponent getFeedMixComponent() {
        return feedMixComponent;
    }
}
