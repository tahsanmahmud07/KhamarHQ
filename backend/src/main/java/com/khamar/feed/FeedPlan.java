package com.khamar.feed;

import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.util.List;

/** An immutable daily feed plan: the feed items and the total daily cost (scale 2). */
public record FeedPlan(List<FeedItem> items, BigDecimal dailyCost) {

    public FeedPlan {
        items = List.copyOf(Validation.requireNonNull(items, "items"));
        dailyCost = Validation.requireNonNegativeMoney(dailyCost, "dailyCost");
    }
}
