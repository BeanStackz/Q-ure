package com.beanstack.qure.ai.patienthistory;

import org.springframework.stereotype.Component;

@Component
public class PatientHistorySummaryValidator {

    private static final int MAX_TEXT_LENGTH = 10_000;
    private static final int MAX_LIST_ITEMS = 50;
    private static final int MAX_LIST_ITEM_LENGTH = 2_000;

    public void validate(PatientHistorySummaryContent content) {

        if (content == null) {
            throw new IllegalArgumentException(
                    "AI returned an empty patient history summary"
            );
        }

        validateText(content.overview(), "overview");
        validateText(
                content.chronologicalClinicalCourse(),
                "chronologicalClinicalCourse"
        );
        validateText(content.historicalTreatments(), "historicalTreatments");
        validateText(
                content.finalizedPrescriptionHistory(),
                "finalizedPrescriptionHistory"
        );
        validateText(content.followUpHistory(), "followUpHistory");

        validateList(content.documentedConditions(), "documentedConditions");
        validateList(
                content.recurringDocumentedFindings(),
                "recurringDocumentedFindings"
        );
        validateList(content.missingInformation(), "missingInformation");
        validateList(content.uncertainties(), "uncertainties");
    }

    private void validateText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "AI summary field is empty: " + field
            );
        }

        if (value.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException(
                    "AI summary field exceeds limit: " + field
            );
        }
    }

    private void validateList(
            java.util.List<String> values,
            String field
    ) {
        if (values == null || values.size() > MAX_LIST_ITEMS) {
            throw new IllegalArgumentException(
                    "Invalid AI summary list: " + field
            );
        }

        for (String value : values) {
            if (value == null
                    || value.isBlank()
                    || value.length() > MAX_LIST_ITEM_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid AI summary list item: " + field
                );
            }
        }
    }
}