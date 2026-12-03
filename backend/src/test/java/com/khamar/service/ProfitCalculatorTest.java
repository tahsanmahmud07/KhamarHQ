package com.khamar.service;

import com.khamar.domain.enums.Species;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.UnsupportedSpeciesException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ProfitCalculatorTest {

    private final ProfitCalculator calculator = new ProfitCalculator();

    @Test
    void totalInvestmentSumsAllParts() {
        BigDecimal total = calculator.totalInvestment(
                new BigDecimal("60000"),
                new BigDecimal("20000"),
                new BigDecimal("5000"),
                new BigDecimal("3000"));
        assertEquals(new BigDecimal("88000.00"), total);
    }

    @Test
    void totalInvestmentAllowsZeroAndRejectsNegative() {
        assertEquals(new BigDecimal("0.00"),
                calculator.totalInvestment(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
        assertThrows(InvalidInputException.class, () ->
                calculator.totalInvestment(new BigDecimal("-1"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void monthlyCostSumsAllPartsAndRejectsNegative() {
        BigDecimal cost = calculator.monthlyCost(
                new BigDecimal("6000"),
                new BigDecimal("3000"),
                new BigDecimal("500"),
                new BigDecimal("500"));
        assertEquals(new BigDecimal("10000.00"), cost);
        assertThrows(InvalidInputException.class, () ->
                calculator.monthlyCost(BigDecimal.ZERO, new BigDecimal("-10"), BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void monthlyRevenueMultipliesUnitsAndPrice() {
        assertEquals(new BigDecimal("18000.00"),
                calculator.monthlyRevenue(new BigDecimal("300"), new BigDecimal("60.00")));
        assertEquals(new BigDecimal("0.00"),
                calculator.monthlyRevenue(BigDecimal.ZERO, new BigDecimal("60.00")));
        assertThrows(InvalidInputException.class, () ->
                calculator.monthlyRevenue(new BigDecimal("-1"), new BigDecimal("60")));
    }

    @Test
    void breakEvenMonthsRoundsUpAndHandlesNoBreakEven() {
        // Exact: 88000 / (18000 - 10000) = 11
        assertEquals(Optional.of(11), calculator.breakEvenMonths(
                new BigDecimal("88000"), new BigDecimal("18000"), new BigDecimal("10000")));
        // Ceil: 90000 / 8000 = 11.25 -> 12
        assertEquals(Optional.of(12), calculator.breakEvenMonths(
                new BigDecimal("90000"), new BigDecimal("18000"), new BigDecimal("10000")));
        // Zero investment breaks even in 0 months when net > 0
        assertEquals(Optional.of(0), calculator.breakEvenMonths(
                BigDecimal.ZERO, new BigDecimal("1000"), new BigDecimal("500")));
        // Revenue == cost -> never breaks even
        assertEquals(Optional.empty(), calculator.breakEvenMonths(
                new BigDecimal("50000"), new BigDecimal("10000"), new BigDecimal("10000")));
        // Revenue < cost -> never breaks even
        assertEquals(Optional.empty(), calculator.breakEvenMonths(
                new BigDecimal("50000"), new BigDecimal("8000"), new BigDecimal("10000")));
    }

    @Test
    void roiPercentCalculatesPositiveNegativeAndRejectsZeroCost() {
        assertEquals(new BigDecimal("20.00"),
                calculator.roiPercent(new BigDecimal("120000"), new BigDecimal("100000")));
        assertEquals(new BigDecimal("-20.00"),
                calculator.roiPercent(new BigDecimal("80000"), new BigDecimal("100000")));
        assertEquals(new BigDecimal("-100.00"),
                calculator.roiPercent(BigDecimal.ZERO, new BigDecimal("100000")));
        assertThrows(InvalidInputException.class, () ->
                calculator.roiPercent(new BigDecimal("1000"), BigDecimal.ZERO));
    }

    @Test
    void fatteningProfitCalculatesProfitAndLoss() {
        // 95000 - 60000 - 150 * 120 = 17000.00
        assertEquals(new BigDecimal("17000.00"), calculator.fatteningProfit(
                new BigDecimal("60000"), new BigDecimal("150.00"), 120, new BigDecimal("95000")));
        // Loss case
        assertEquals(new BigDecimal("-5000.00"), calculator.fatteningProfit(
                new BigDecimal("60000"), new BigDecimal("150.00"), 100, new BigDecimal("70000")));
        // Zero days
        assertEquals(new BigDecimal("5000.00"), calculator.fatteningProfit(
                new BigDecimal("60000"), new BigDecimal("150.00"), 0, new BigDecimal("65000")));
        // Negative days rejected
        assertThrows(InvalidInputException.class, () -> calculator.fatteningProfit(
                new BigDecimal("60000"), new BigDecimal("150.00"), -1, new BigDecimal("95000")));
    }

    @Test
    void fatteningTargetCalculatesRealisticAndUnrealisticTargets() {
        LocalDate today = LocalDate.of(2026, 3, 1);
        LocalDate targetDate = today.plusDays(100);

        // Cow: 250 -> 310 kg in 100 days = 0.6 kg/day <= 0.8 max
        FatteningTarget realistic = calculator.fatteningTarget(Species.COW, 250.0, 310.0, today, targetDate);
        assertEquals(100, realistic.daysLeft());
        assertEquals(0.6, realistic.requiredDailyGainKg(), 1e-6);
        assertTrue(realistic.realistic());

        // Cow: 250 -> 400 kg in 100 days = 1.5 kg/day > 0.8 max
        FatteningTarget unrealistic = calculator.fatteningTarget(Species.COW, 250.0, 400.0, today, targetDate);
        assertEquals(100, unrealistic.daysLeft());
        assertEquals(1.5, unrealistic.requiredDailyGainKg(), 1e-6);
        assertFalse(unrealistic.realistic());

        // Goat: 20 -> 28 kg in 100 days = 0.08 kg/day <= 0.10 max
        FatteningTarget goatTarget = calculator.fatteningTarget(Species.GOAT, 20.0, 28.0, today, targetDate);
        assertTrue(goatTarget.realistic());
    }

    @Test
    void fatteningTargetRejectsInvalidInputsAndSheep() {
        LocalDate today = LocalDate.of(2026, 3, 1);
        // Same day or past
        assertThrows(InvalidInputException.class, () ->
                calculator.fatteningTarget(Species.COW, 250.0, 300.0, today, today));
        assertThrows(InvalidInputException.class, () ->
                calculator.fatteningTarget(Species.COW, 250.0, 300.0, today, today.minusDays(5)));
        // Target <= current
        assertThrows(InvalidInputException.class, () ->
                calculator.fatteningTarget(Species.COW, 250.0, 250.0, today, today.plusDays(30)));
        assertThrows(InvalidInputException.class, () ->
                calculator.fatteningTarget(Species.COW, 250.0, 200.0, today, today.plusDays(30)));
        // Non-positive weight
        assertThrows(InvalidInputException.class, () ->
                calculator.fatteningTarget(Species.COW, 0.0, 100.0, today, today.plusDays(30)));
        // Sheep unsupported
        assertThrows(UnsupportedSpeciesException.class, () ->
                calculator.fatteningTarget(Species.SHEEP, 20.0, 30.0, today, today.plusDays(30)));
    }
}
