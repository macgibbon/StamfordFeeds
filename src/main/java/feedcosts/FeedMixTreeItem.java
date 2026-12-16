package feedcosts;

import javafx.scene.control.TreeItem;

public class FeedMixTreeItem extends TreeItem<FeedMix> {
    private FeedMix feedMix;

    public FeedMixTreeItem(FeedMix feedMix) {
        super(feedMix);
        this.feedMix = feedMix;
    }

    public FeedMix getFeedMix() {
        return feedMix;
    }

}
