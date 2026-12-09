
package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.DiagnosisCodeSystem;
import com.beanstack.qure.consultation.domain.DiagnosisType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConsultationDiagnosisRequest(

        @NotBlank
        @Size(max = 255)
        String diagnosisName,

        @Size(max = 50)
        String diagnosisCode,

        DiagnosisCodeSystem codeSystem,

        @NotNull
        DiagnosisType diagnosisType,

        String clinicalNotes

) {
}
