package com.hms.appointment.dto;

import com.hms.appointment.domain.Appointment;
import com.hms.appointment.domain.OpdToken;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    public record DoctorDto(
            String publicId,
            String fullName,
            String specialization,
            String qualification,
            String registrationNumber,
            String departmentName,
            int defaultSlotMinutes,
            BigDecimal consultationFee,
            BigDecimal followupFee
    ) {}

    public record ScheduleSlotDto(
            LocalTime startTime,
            LocalTime endTime,
            boolean available
    ) {}

    public record BookAppointmentRequest(
            @NotBlank String patientPublicId,
            @NotBlank String doctorPublicId,
            @NotNull LocalDate appointmentDate,
            @NotNull LocalTime slotStartTime,
            @NotNull Appointment.BookingType bookingType,
            String chiefComplaint
    ) {}

    public record AppointmentResponse(
            String publicId,
            String patientPublicId,
            String patientUhid,
            String patientName,
            String doctorPublicId,
            String doctorName,
            String departmentName,
            LocalDate appointmentDate,
            LocalTime slotStartTime,
            LocalTime slotEndTime,
            Appointment.BookingType bookingType,
            Appointment.Status status,
            String chiefComplaint,
            BigDecimal consultationFee,
            Integer tokenNumber,
            OpdToken.QueueStatus queueStatus,
            Instant createdAt
    ) {}

    public record QueueEntryResponse(
            String appointmentPublicId,
            String patientPublicId,
            String patientUhid,
            String patientName,
            String doctorPublicId,
            String doctorName,
            int tokenNumber,
            OpdToken.Priority priority,
            OpdToken.QueueStatus queueStatus,
            Appointment.Status appointmentStatus,
            LocalTime slotStartTime,
            Instant calledAt
    ) {}

    public record UpdateAppointmentStatusRequest(
            @NotNull Appointment.Status status,
            String reason
    ) {}

    public record UpdateQueueStatusRequest(
            @NotNull OpdToken.QueueStatus queueStatus
    ) {}
}
