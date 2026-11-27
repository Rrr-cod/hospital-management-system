package com.hms.patient.dto;

import com.hms.patient.domain.AbdmLink;
import com.hms.patient.domain.Patient;
import com.hms.patient.domain.PatientConsent;
import com.hms.patient.domain.PatientDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PatientDtos {

    private PatientDtos() {}

    public record ConsentItemRequest(
            @NotNull PatientConsent.Purpose purpose,
            @NotBlank String policyVersion,
            boolean granted,
            @NotNull PatientConsent.CaptureChannel captureChannel
    ) {}

    public record RegisterPatientRequest(
            @NotBlank @Size(max = 100) String firstName,
            @Size(max = 100) String middleName,
            @Size(max = 100) String lastName,
            @PastOrPresent LocalDate dateOfBirth,
            Integer ageYearsApprox,
            @NotNull Patient.Gender gender,
            Patient.BloodGroup bloodGroup,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Must be a valid 10-digit Indian mobile number")
            String phone,
            @Email String email,
            String address,
            String city,
            String state,
            @Pattern(regexp = "^\\d{6}$", message = "Pincode must be 6 digits") String pincode,
            String emergencyContactName,
            String emergencyContactPhone,
            String emergencyContactRelation,
            String allergiesSummary,
            String chronicConditionsSummary,
            String abhaAddress,
            String preferredLocale,
            @Valid List<ConsentItemRequest> consents
    ) {}

    public record PatientSummaryResponse(
            String publicId,
            String uhid,
            String fullName,
            String ageDisplay,
            Patient.Gender gender,
            Patient.BloodGroup bloodGroup,
            String phoneMasked,
            String city,
            String abhaAddress,
            AbdmLink.VerificationStatus abhaVerificationStatus,
            Instant createdAt
    ) {}

    public record ConsentResponse(
            Long id,
            PatientConsent.Purpose purpose,
            String policyVersion,
            boolean granted,
            PatientConsent.CaptureChannel channel,
            Instant grantedAt,
            Instant revokedAt
    ) {}

    public record DocumentResponse(
            String publicId,
            PatientDocument.DocumentType documentType,
            String title,
            String contentType,
            long fileSizeBytes,
            Instant createdAt
    ) {}

    public record PatientDetailResponse(
            String publicId,
            String uhid,
            String firstName,
            String middleName,
            String lastName,
            String fullName,
            LocalDate dateOfBirth,
            Integer ageYearsApprox,
            String ageDisplay,
            Patient.Gender gender,
            Patient.BloodGroup bloodGroup,
            String phone,
            String email,
            String address,
            String city,
            String state,
            String pincode,
            String emergencyContactName,
            String emergencyContactPhone,
            String emergencyContactRelation,
            String allergiesSummary,
            String chronicConditionsSummary,
            String preferredLocale,
            String abhaAddress,
            AbdmLink.VerificationStatus abhaVerificationStatus,
            List<ConsentResponse> consents,
            List<DocumentResponse> documents,
            Instant createdAt
    ) {}

    public record LinkAbdmRequest(
            @Pattern(regexp = "^\\d{14}$", message = "ABHA number must be 14 digits") String abhaNumber,
            @NotBlank @Size(max = 100) String abhaAddress
    ) {}
}
