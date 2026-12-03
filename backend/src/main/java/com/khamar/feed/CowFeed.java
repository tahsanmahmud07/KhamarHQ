package com.khamar.feed;

import com.khamar.config.FeedRules;
import com.khamar.domain.enums.Species;

/** Feed strategy for cows: roughage-based mix from the {@code cow.*} feed rules. */
public class CowFeed extends AbstractFeedStrategy {

    public CowFeed(FeedRules rules) {
        super(rules);
    }

    @Override
    protected Species species() {
        return Species.COW;
    }
}
