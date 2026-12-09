package com.beanstack.qure.ai.api;

import com.beanstack.qure.ai.application.PatientHistorySummaryService;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/patients")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_DOCTOR')")
public class DoctorPatientHistorySummaryController {

    private final PatientHistorySummaryService summaryService;

    @PostMapping("/{patientProfileId}/ai-history-summary")
    @ResponseStatus(HttpStatus.CREATED)
    public PatientHistorySummaryDraft generatePatientHistorySummary(
            @PathVariable UUID patientProfileId,
            Authentication authentication
    ) {
        UUID doctorUserId = UUID.fromString(authentication.getName());

        return summaryService.generate(
                doctorUserId,
                patientProfileId
        );
    }
}
