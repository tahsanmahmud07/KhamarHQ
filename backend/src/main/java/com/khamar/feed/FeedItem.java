package com.khamar.feed;

import com.khamar.util.Validation;

/** One feed in a daily plan. {@code feedName} is an i18n key (for example {@code feed.green-grass}). */
public record FeedItem(String feedName, double kgPerDay) {

    public FeedItem {
        feedName = Validation.requireNonBlank(feedName, "feedName");
        if (Double.isNaN(kgPerDay) || kgPerDay < 0) {
            throw new com.khamar.exception.InvalidInputException(com.khamar.i18n.MessageKeys.ERROR_NON_NEGATIVE, "kgPerDay");
        }
    }
}
