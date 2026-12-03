package com.khamar.feed;

import com.khamar.config.FeedRules;
import com.khamar.domain.enums.Species;

/** Feed strategy for goats: browse/leaf-based mix from the {@code goat.*} feed rules. */
public class GoatFeed extends AbstractFeedStrategy {

    public GoatFeed(FeedRules rules) {
        super(rules);
    }

    @Override
    protected Species species() {
        return Species.GOAT;
    }
}
