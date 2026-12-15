package com.beanstack.qure.ai.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.ai.token-budget")
public class AiTokenBudgetProperties {

    private int promptOverheadTokens = 1200;

    private int consultationMaxInputTokens = 10000;

    private int patientHistoryMaxInputTokens = 24000;

    private int consultationMaxOutputTokens = 2000;

    private int patientHistoryMaxOutputTokens = 4000;

    private BigDecimal inputCostPerMillionTokens = BigDecimal.ZERO;

    private BigDecimal outputCostPerMillionTokens = BigDecimal.ZERO;

    private String costCurrency = "USD";

    public BigDecimal getInputCostPerMillionTokens() {
        return inputCostPerMillionTokens;
    }

    public void setInputCostPerMillionTokens(BigDecimal inputCostPerMillionTokens) {
        this.inputCostPerMillionTokens = inputCostPerMillionTokens;
    }

    public BigDecimal getOutputCostPerMillionTokens() {
        return outputCostPerMillionTokens;
    }

    public void setOutputCostPerMillionTokens(BigDecimal outputCostPerMillionTokens) {
        this.outputCostPerMillionTokens = outputCostPerMillionTokens;
    }

    public String getCostCurrency() {
        return costCurrency;
    }

    public void setCostCurrency(String costCurrency) {
        this.costCurrency = costCurrency;
    }

    public int getPromptOverheadTokens() {
        return promptOverheadTokens;
    }

    public void setPromptOverheadTokens(int promptOverheadTokens) {
        this.promptOverheadTokens = promptOverheadTokens;
    }

    public int getConsultationMaxInputTokens() {
        return consultationMaxInputTokens;
    }

    public void setConsultationMaxInputTokens(int consultationMaxInputTokens) {
        this.consultationMaxInputTokens = consultationMaxInputTokens;
    }

    public int getPatientHistoryMaxInputTokens() {
        return patientHistoryMaxInputTokens;
    }

    public void setPatientHistoryMaxInputTokens(int patientHistoryMaxInputTokens) {
        this.patientHistoryMaxInputTokens = patientHistoryMaxInputTokens;
    }

    public int getConsultationMaxOutputTokens() {
        return consultationMaxOutputTokens;
    }

    public void setConsultationMaxOutputTokens(int consultationMaxOutputTokens) {
        this.consultationMaxOutputTokens = consultationMaxOutputTokens;
    }

    public int getPatientHistoryMaxOutputTokens() {
        return patientHistoryMaxOutputTokens;
    }

    public void setPatientHistoryMaxOutputTokens(int patientHistoryMaxOutputTokens) {
        this.patientHistoryMaxOutputTokens = patientHistoryMaxOutputTokens;
    }
}