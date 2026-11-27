package com.hms.appointment.service;

import com.hms.appointment.domain.Appointment;
import com.hms.appointment.domain.DoctorProfile;
import com.hms.appointment.domain.DoctorSchedule;
import com.hms.appointment.domain.OpdToken;
import com.hms.appointment.dto.AppointmentDtos.*;
import com.hms.appointment.repository.AppointmentRepository;
import com.hms.appointment.repository.DoctorProfileRepository;
import com.hms.appointment.repository.DoctorScheduleRepository;
import com.hms.appointment.repository.OpdTokenRepository;
import com.hms.auth.domain.User;
import com.hms.auth.repository.UserRepository;
import com.hms.patient.domain.Patient;
import com.hms.patient.service.PatientService;
import com.hms.shared.audit.PhiAction;
import com.hms.shared.audit.PhiAuditService;
import com.hms.shared.context.TenantContext;
import com.hms.shared.exception.BusinessRuleException;
import com.hms.shared.exception.ConflictException;
import com.hms.shared.exception.ResourceNotFoundException;
import com.hms.shared.util.FinancialYearUtil;
import com.hms.tenant.domain.Department;
import com.hms.tenant.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final Set<Appointment.Status> NON_BLOCKING_STATUSES =
            Set.of(Appointment.Status.CANCELLED, Appointment.Status.NO_SHOW);

    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final AppointmentRepository appointmentRepository;
    private final OpdTokenRepository tokenRepository;
    private final PatientService patientService;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PhiAuditService auditService;

    @Transactional(readOnly = true)
    public List<DoctorDto> listDoctors() {
        Long orgId = TenantContext.requireOrgId();
        return doctorProfileRepository.findByOrgIdOrderByIdAsc(orgId).stream()
                .map(doc -> {
                    String name = userRepository.findById(doc.getUserId()).map(User::getFullName).orElse("Doctor");
                    String dept = departmentRepository.findById(doc.getDepartmentId()).map(Department::getName).orElse("General");
                    return new DoctorDto(
                            doc.getPublicId(), name, doc.getSpecialization(), doc.getQualification(),
                            doc.getRegistrationNumber(), dept, doc.getDefaultSlotMinutes(),
                            doc.getConsultationFee(), doc.getFollowupFee()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleSlotDto> getAvailableSlots(String doctorPublicId, LocalDate date) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();

        DoctorProfile doc = requireDoctorByPublicId(orgId, doctorPublicId);
        int dow = date.getDayOfWeek().getValue();
        List<DoctorSchedule> schedules = scheduleRepository
                .findByOrgIdAndBranchIdAndDoctorIdAndDayOfWeekAndActiveTrue(orgId, branchId, doc.getId(), dow);

        Set<LocalTime> bookedStarts = appointmentRepository
                .findByOrgIdAndBranchIdAndDoctorIdAndAppointmentDateAndStatusNotIn(
                        orgId, branchId, doc.getId(), date, NON_BLOCKING_STATUSES)
                .stream()
                .filter(a -> a.getBookingType() != Appointment.BookingType.WALK_IN)
                .map(Appointment::getSlotStartTime)
                .collect(Collectors.toSet());

        List<ScheduleSlotDto> slots = new ArrayList<>();
        for (DoctorSchedule sched : schedules) {
            LocalTime cursor = sched.getStartTime();
            int step = Math.max(sched.getSlotDurationMinutes(), 5);
            while (!cursor.plusMinutes(step).isAfter(sched.getEndTime())) {
                LocalTime end = cursor.plusMinutes(step);
                slots.add(new ScheduleSlotDto(cursor, end, !bookedStarts.contains(cursor)));
                cursor = end;
            }
        }
        return slots;
    }

    @Transactional
    public AppointmentResponse bookAppointment(BookAppointmentRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Long actorId = TenantContext.requireUserId();

        Patient patient = patientService.requireEntityByPublicId(orgId, req.patientPublicId());
        DoctorProfile doctor = requireDoctorByPublicId(orgId, req.doctorPublicId());

        Appointment appt = new Appointment();
        appt.setOrgId(orgId);
        appt.setBranchId(branchId);
        appt.setPatientId(patient.getId());
        appt.setDoctorId(doctor.getId());
        appt.setDepartmentId(doctor.getDepartmentId());
        appt.setAppointmentDate(req.appointmentDate());
        appt.setSlotStartTime(req.slotStartTime());
        appt.setSlotEndTime(req.slotStartTime().plusMinutes(doctor.getDefaultSlotMinutes()));
        appt.setBookingType(req.bookingType());
        appt.setBookingSource(Appointment.BookingSource.RECEPTION);
        appt.setChiefComplaint(req.chiefComplaint());
        appt.setCreatedBy(actorId);

        if (req.bookingType() == Appointment.BookingType.WALK_IN || req.bookingType() == Appointment.BookingType.EMERGENCY) {
            appt.setStatus(Appointment.Status.CHECKED_IN);
        } else {
            appt.setStatus(Appointment.Status.BOOKED);
        }

        try {
            appt = appointmentRepository.saveAndFlush(appt);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("APPOINTMENT_SLOT_TAKEN", "error.conflict",
                    "Selected time slot is already booked for this doctor.");
        }

        OpdToken token = null;
        if (appt.getStatus() == Appointment.Status.CHECKED_IN) {
            token = createTokenForAppointment(orgId, branchId, appt,
                    req.bookingType() == Appointment.BookingType.EMERGENCY
                            ? OpdToken.Priority.EMERGENCY
                            : OpdToken.Priority.NORMAL);
        }

        auditService.logForCurrentActor(PhiAction.CREATE, "APPOINTMENT", appt.getPublicId(), patient.getId(),
                Map.of("date", req.appointmentDate().toString(), "slot", req.slotStartTime().toString()));

        return toResponse(orgId, appt, patient, doctor, token);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> listAppointmentsForDate(LocalDate date) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        LocalDate target = date != null ? date : LocalDate.now(FinancialYearUtil.INDIA_ZONE);

        return appointmentRepository.findByOrgIdAndBranchIdAndAppointmentDateOrderBySlotStartTimeAsc(orgId, branchId, target)
                .stream()
                .map(appt -> {
                    Patient patient = patientService.requireEntityById(orgId, appt.getPatientId());
                    DoctorProfile doc = doctorProfileRepository.findById(appt.getDoctorId()).orElseThrow();
                    OpdToken token = tokenRepository.findByOrgIdAndAppointmentId(orgId, appt.getId()).orElse(null);
                    return toResponse(orgId, appt, patient, doc, token);
                })
                .toList();
    }

    @Transactional
    public AppointmentResponse updateStatus(String appointmentPublicId, UpdateAppointmentStatusRequest req) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        Appointment appt = requireAppointmentByPublicId(orgId, appointmentPublicId);

        if (appt.getStatus() == Appointment.Status.COMPLETED && req.status() == Appointment.Status.CANCELLED) {
            throw new BusinessRuleException("APPT_ALREADY_COMPLETED", "error.conflict", "Cannot cancel a completed consultation.");
        }

        appt.setStatus(req.status());
        if (req.status() == Appointment.Status.CANCELLED) {
            appt.setCancellationReason(req.reason());
        }
        appt = appointmentRepository.save(appt);

        OpdToken token = tokenRepository.findByOrgIdAndAppointmentId(orgId, appt.getId()).orElse(null);
        if (req.status() == Appointment.Status.CHECKED_IN && token == null) {
            token = createTokenForAppointment(orgId, branchId, appt, OpdToken.Priority.NORMAL);
        }

        Patient patient = patientService.requireEntityById(orgId, appt.getPatientId());
        DoctorProfile doc = doctorProfileRepository.findById(appt.getDoctorId()).orElseThrow();
        return toResponse(orgId, appt, patient, doc, token);
    }

    @Transactional(readOnly = true)
    public List<QueueEntryResponse> getLiveQueue(LocalDate date) {
        Long orgId = TenantContext.requireOrgId();
        Long branchId = TenantContext.requireBranchId();
        LocalDate target = date != null ? date : LocalDate.now(FinancialYearUtil.INDIA_ZONE);

        return tokenRepository.findByOrgIdAndBranchIdAndTokenDateOrderByTokenNumberAsc(orgId, branchId, target)
                .stream()
                .map(tok -> {
                    Appointment appt = appointmentRepository.findById(tok.getAppointmentId()).orElseThrow();
                    Patient patient = patientService.requireEntityById(orgId, appt.getPatientId());
                    DoctorProfile doc = doctorProfileRepository.findById(tok.getDoctorId()).orElseThrow();
                    String docName = userRepository.findById(doc.getUserId()).map(User::getFullName).orElse("Doctor");
                    return new QueueEntryResponse(
                            appt.getPublicId(),
                            patient.getPublicId(),
                            patient.getUhid(),
                            patient.getFullName(),
                            doc.getPublicId(),
                            docName,
                            tok.getTokenNumber(),
                            tok.getPriority(),
                            tok.getQueueStatus(),
                            appt.getStatus(),
                            appt.getSlotStartTime(),
                            tok.getCalledAt()
                    );
                })
                .toList();
    }

    @Transactional
    public QueueEntryResponse updateQueueStatus(String appointmentPublicId, OpdToken.QueueStatus newStatus) {
        Long orgId = TenantContext.requireOrgId();
        Appointment appt = requireAppointmentByPublicId(orgId, appointmentPublicId);
        OpdToken token = tokenRepository.findByOrgIdAndAppointmentId(orgId, appt.getId())
                .orElseThrow(() -> new BusinessRuleException("NO_TOKEN", "error.conflict", "Patient must be checked in first."));

        token.setQueueStatus(newStatus);
        if (newStatus == OpdToken.QueueStatus.CALLED) {
            token.setCalledAt(Instant.now());
        } else if (newStatus == OpdToken.QueueStatus.IN_ROOM) {
            appt.setStatus(Appointment.Status.IN_CONSULTATION);
            appointmentRepository.save(appt);
        } else if (newStatus == OpdToken.QueueStatus.DONE) {
            token.setCompletedAt(Instant.now());
            appt.setStatus(Appointment.Status.COMPLETED);
            appointmentRepository.save(appt);
        } else if (newStatus == OpdToken.QueueStatus.VITALS_DONE) {
            appt.setStatus(Appointment.Status.IN_VITALS);
            appointmentRepository.save(appt);
        }
        token = tokenRepository.save(token);

        Patient patient = patientService.requireEntityById(orgId, appt.getPatientId());
        DoctorProfile doc = doctorProfileRepository.findById(token.getDoctorId()).orElseThrow();
        String docName = userRepository.findById(doc.getUserId()).map(User::getFullName).orElse("Doctor");

        return new QueueEntryResponse(
                appt.getPublicId(), patient.getPublicId(), patient.getUhid(), patient.getFullName(),
                doc.getPublicId(), docName, token.getTokenNumber(), token.getPriority(),
                token.getQueueStatus(), appt.getStatus(), appt.getSlotStartTime(), token.getCalledAt()
        );
    }

    @Transactional(readOnly = true)
    public DoctorProfile requireDoctorByPublicId(Long orgId, String publicId) {
        return doctorProfileRepository.findByOrgIdAndPublicId(orgId, publicId)
                .orElseThrow(() -> new ResourceNotFoundException("DOCTOR_NOT_FOUND", "Doctor not found"));
    }

    @Transactional(readOnly = true)
    public DoctorProfile requireDoctorById(Long doctorId) {
        return doctorProfileRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("DOCTOR_NOT_FOUND", "Doctor not found"));
    }

    @Transactional(readOnly = true)
    public Appointment requireAppointmentByPublicId(Long orgId, String publicId) {
        return appointmentRepository.findByOrgIdAndPublicId(orgId, publicId)
                .orElseThrow(() -> new ResourceNotFoundException("APPOINTMENT_NOT_FOUND", "Appointment not found"));
    }

    @Transactional(readOnly = true)
    public String resolveDoctorName(DoctorProfile doc) {
        return userRepository.findById(doc.getUserId()).map(User::getFullName).orElse("Doctor");
    }

    private OpdToken createTokenForAppointment(Long orgId, Long branchId, Appointment appt, OpdToken.Priority priority) {
        int nextNum = tokenRepository.findMaxTokenNumber(orgId, branchId, appt.getDoctorId(), appt.getAppointmentDate()) + 1;
        OpdToken token = new OpdToken();
        token.setOrgId(orgId);
        token.setBranchId(branchId);
        token.setAppointmentId(appt.getId());
        token.setDoctorId(appt.getDoctorId());
        token.setTokenDate(appt.getAppointmentDate());
        token.setTokenNumber(nextNum);
        token.setPriority(priority);
        token.setQueueStatus(OpdToken.QueueStatus.WAITING);
        return tokenRepository.save(token);
    }

    private AppointmentResponse toResponse(Long orgId, Appointment appt, Patient patient, DoctorProfile doc, OpdToken token) {
        String docName = userRepository.findById(doc.getUserId()).map(User::getFullName).orElse("Doctor");
        String deptName = departmentRepository.findById(appt.getDepartmentId()).map(Department::getName).orElse("General");
        return new AppointmentResponse(
                appt.getPublicId(),
                patient.getPublicId(),
                patient.getUhid(),
                patient.getFullName(),
                doc.getPublicId(),
                docName,
                deptName,
                appt.getAppointmentDate(),
                appt.getSlotStartTime(),
                appt.getSlotEndTime(),
                appt.getBookingType(),
                appt.getStatus(),
                appt.getChiefComplaint(),
                doc.getConsultationFee(),
                token != null ? token.getTokenNumber() : null,
                token != null ? token.getQueueStatus() : null,
                appt.getCreatedAt()
        );
    }
}
