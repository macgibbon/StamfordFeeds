package feedcosts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FeedMixComponentTest {

    @Test
    void toStringUsesExpectedFormat() {
        FeedMixComponent component = new FeedMixComponent("Mix1", "Corn20", "Ground Corn", 500.0);

        assertEquals("500.0 lbs of Corn20(Ground Corn)", component.toString());
    }
}
