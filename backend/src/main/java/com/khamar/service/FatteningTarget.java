package com.khamar.service;

/**
 * Result of {@link ProfitCalculator#fatteningTarget}: days until the target date, the daily gain needed to reach the
 * target weight, and whether that gain is realistic for the species.
 */
public record FatteningTarget(int daysLeft, double requiredDailyGainKg, boolean realistic) {
}
