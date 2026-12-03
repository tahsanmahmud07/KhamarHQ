package com.khamar.feed;

import com.khamar.domain.Animal;

/** Strategy that computes a daily feed plan for an animal; the goal is read from {@code animal.getGoal()}. */
public interface FeedStrategy {

    FeedPlan plan(Animal animal);
}
