package com.hms.appointment.api;

import com.hms.appointment.dto.AppointmentDtos.*;
import com.hms.appointment.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping("/doctors")
    public ResponseEntity<List<DoctorDto>> listDoctors() {
        return ResponseEntity.ok(appointmentService.listDoctors());
    }

    @GetMapping("/appointments/slots")
    @PreAuthorize("hasAuthority('APPT_READ')")
    public ResponseEntity<List<ScheduleSlotDto>> getSlots(
            @RequestParam String doctorPublicId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(appointmentService.getAvailableSlots(doctorPublicId, date));
    }

    @PostMapping("/appointments")
    @PreAuthorize("hasAuthority('APPT_WRITE')")
    public ResponseEntity<AppointmentResponse> bookAppointment(@Valid @RequestBody BookAppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.bookAppointment(request));
    }

    @GetMapping("/appointments")
    @PreAuthorize("hasAuthority('APPT_READ')")
    public ResponseEntity<List<AppointmentResponse>> listAppointments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(appointmentService.listAppointmentsForDate(date));
    }

    @PatchMapping("/appointments/{publicId}/status")
    @PreAuthorize("hasAuthority('APPT_WRITE')")
    public ResponseEntity<AppointmentResponse> updateStatus(
            @PathVariable String publicId,
            @Valid @RequestBody UpdateAppointmentStatusRequest request
    ) {
        return ResponseEntity.ok(appointmentService.updateStatus(publicId, request));
    }

    @GetMapping("/opd-queue")
    @PreAuthorize("hasAuthority('QUEUE_READ')")
    public ResponseEntity<List<QueueEntryResponse>> getLiveQueue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(appointmentService.getLiveQueue(date));
    }

    @PatchMapping("/opd-queue/{appointmentPublicId}/call")
    @PreAuthorize("hasAuthority('QUEUE_WRITE')")
    public ResponseEntity<QueueEntryResponse> updateQueueStatus(
            @PathVariable String appointmentPublicId,
            @Valid @RequestBody UpdateQueueStatusRequest request
    ) {
        return ResponseEntity.ok(appointmentService.updateQueueStatus(appointmentPublicId, request.queueStatus()));
    }
}
