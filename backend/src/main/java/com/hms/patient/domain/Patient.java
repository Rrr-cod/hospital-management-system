package com.hms.patient.domain;

import com.hms.shared.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "patients")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class Patient extends SoftDeletableEntity {

    public enum Gender { MALE, FEMALE, OTHER, UNKNOWN }
    public enum BloodGroup { A_POS, A_NEG, B_POS, B_NEG, AB_POS, AB_NEG, O_POS, O_NEG, UNKNOWN }

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "registered_branch_id", nullable = false)
    private Long registeredBranchId;

    @Column(name = "uhid", nullable = false, length = 40)
    private String uhid;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "middle_name", length = 100)
    private String middleName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "age_years_approx")
    private Integer ageYearsApprox;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 16)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group", nullable = false, length = 16)
    private BloodGroup bloodGroup = BloodGroup.UNKNOWN;

    @Column(name = "phone_enc", nullable = false, columnDefinition = "VARBINARY(256)")
    private byte[] phoneEnc;

    @Column(name = "phone_hash", nullable = false, columnDefinition = "CHAR(64)")
    private String phoneHash;

    @Column(name = "alt_phone_enc", columnDefinition = "VARBINARY(256)")
    private byte[] altPhoneEnc;

    @Column(name = "email_enc", columnDefinition = "VARBINARY(512)")
    private byte[] emailEnc;

    @Column(name = "email_hash", columnDefinition = "CHAR(64)")
    private String emailHash;

    @Column(name = "address_enc", columnDefinition = "VARBINARY(1024)")
    private byte[] addressEnc;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "emergency_contact_name", length = 150)
    private String emergencyContactName;

    @Column(name = "emergency_contact_phone_enc", columnDefinition = "VARBINARY(256)")
    private byte[] emergencyContactPhoneEnc;

    @Column(name = "emergency_contact_relation", length = 50)
    private String emergencyContactRelation;

    @Column(name = "allergies_summary", columnDefinition = "TEXT")
    private String allergiesSummary;

    @Column(name = "chronic_conditions_summary", columnDefinition = "TEXT")
    private String chronicConditionsSummary;

    @Column(name = "preferred_locale", nullable = false, length = 10)
    private String preferredLocale = "en";

    @Column(name = "portal_user_id")
    private Long portalUserId;

    @Column(name = "is_anonymized", nullable = false)
    private boolean anonymized = false;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    public String getFullName() {
        StringBuilder sb = new StringBuilder(firstName);
        if (middleName != null && !middleName.isBlank()) {
            sb.append(' ').append(middleName);
        }
        if (lastName != null && !lastName.isBlank()) {
            sb.append(' ').append(lastName);
        }
        return sb.toString();
    }
}
