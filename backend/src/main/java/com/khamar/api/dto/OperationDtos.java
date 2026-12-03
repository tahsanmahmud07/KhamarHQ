package com.khamar.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Tasks, transactions, finance summary, health advice, assistant, meta options, and health status DTO records. */
public final class OperationDtos {

    private OperationDtos() {
    }

    public record TaskDto(String id, String titleKey, String title, LocalDate dueDate,
                          boolean done, String animalId, String type) {
    }

    public record CreateTransactionRequest(BigDecimal amount, String type, String category,
                                           LocalDate date, String animalId, String note) {
    }

    public record TransactionDto(String id, BigDecimal amount, String type, String category,
                                 LocalDate date, String animalId, String note) {
    }

    public record FinanceSummaryDto(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal profit,
                                    Map<String, BigDecimal> expenseByCategory,
                                    Map<String, BigDecimal> profitByAnimal) {
    }

    public record HealthAdviceRequest(String species, List<String> symptoms, String language) {
    }

    public record HealthAdviceDto(List<String> matchedSymptoms, List<String> possibleIssues,
                                  List<String> firstAidSteps, String severity, boolean callVetNow,
                                  String vetContactHint, String aiExplanation, String disclaimer) {
    }

    public record AssistantAskRequest(String question, String language) {
    }

    public record AssistantAnswerDto(String answer) {
    }

    public record FallbackDataDto(String fallbackText) {
    }

    public record OptionItemDto(String key, String label) {
    }

    public record MetaOptionsDto(List<String> goals, List<String> species, List<String> categories,
                                 List<String> severities, List<String> languages,
                                 List<String> transactionTypes, List<String> taskTypes,
                                 List<String> doseTypes, Map<String, List<OptionItemDto>> symptoms) {
    }

    public record HealthStatusDto(String status) {
    }
}
