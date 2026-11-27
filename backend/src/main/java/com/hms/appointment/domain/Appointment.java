package com.hms.appointment.domain;

import com.hms.shared.domain.TenantScopedEntity;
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

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "appointments")
@Filter(name = "tenantFilter", condition = "org_id = :orgId")
@Getter
@Setter
@NoArgsConstructor
public class Appointment extends TenantScopedEntity {

    public enum BookingType { SCHEDULED, WALK_IN, FOLLOW_UP, EMERGENCY }
    public enum BookingSource { RECEPTION, PATIENT_PORTAL, DOCTOR_FOLLOWUP }
    public enum Status { BOOKED, CHECKED_IN, IN_VITALS, IN_CONSULTATION, COMPLETED, CANCELLED, NO_SHOW }

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private String publicId = UUID.randomUUID().toString();

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(name = "slot_start_time", nullable = false)
    private LocalTime slotStartTime;

    @Column(name = "slot_end_time", nullable = false)
    private LocalTime slotEndTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_type", nullable = false, length = 20)
    private BookingType bookingType = BookingType.SCHEDULED;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_source", nullable = false, length = 20)
    private BookingSource bookingSource = BookingSource.RECEPTION;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private Status status = Status.BOOKED;

    @Column(name = "chief_complaint", length = 500)
    private String chiefComplaint;

    @Column(name = "cancellation_reason", length = 255)
    private String cancellationReason;

    @Column(name = "reminder_sent_at")
    private Instant reminderSentAt;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;
}
