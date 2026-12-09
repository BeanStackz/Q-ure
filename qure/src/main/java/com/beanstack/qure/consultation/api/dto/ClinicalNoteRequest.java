
package com.beanstack.qure.consultation.api.dto;

import jakarta.validation.constraints.Size;

public record ClinicalNoteRequest(

        @Size(max = 1000)
        String chiefComplaint,

        String historyOfPresentIllness,

        String examinationNotes,

        String assessment,

        String treatmentPlan,

        String followUpInstructions

) {
}
