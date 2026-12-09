package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.ConsultationSummaryContent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConsultationSummaryValidator {

    private static final int MAX_FIELD_LENGTH = 4000;
    private static final int MAX_LIST_ITEMS = 30;
    private static final int MAX_LIST_ITEM_LENGTH = 1000;

    public void validate(ConsultationSummaryContent content) {

        if (content == null) {
            throw new IllegalArgumentException(
                    "AI returned an empty summary"
            );
        }

        validateField(content.chiefComplaintSummary());
        validateField(content.clinicalHistorySummary());
        validateField(content.examinationFindingsSummary());
        validateField(content.vitalsSummary());
        validateField(content.treatmentPlanSummary());
        validateField(content.prescriptionSummary());
        validateField(content.followUpInstructionsSummary());

        validateList(content.documentedDiagnoses());
        validateList(content.missingInformation());
        validateList(content.uncertainties());
    }

    private void validateField(String value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "AI summary contains a missing required field"
            );
        }

        if (value.length() > MAX_FIELD_LENGTH) {
            throw new IllegalArgumentException(
                    "AI summary field exceeds the permitted length"
            );
        }
    }

    private void validateList(List<String> values) {
        if (values == null || values.size() > MAX_LIST_ITEMS) {
            throw new IllegalArgumentException(
                    "AI summary contains an invalid list"
            );
        }

        for (String value : values) {
            if (value == null || value.length() > MAX_LIST_ITEM_LENGTH) {
                throw new IllegalArgumentException(
                        "AI summary contains an invalid list item"
                );
            }
        }
    }
}