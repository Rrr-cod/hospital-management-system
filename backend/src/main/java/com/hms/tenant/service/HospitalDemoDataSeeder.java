package com.hms.tenant.service;

import com.hms.appointment.domain.DoctorProfile;
import com.hms.appointment.domain.DoctorSchedule;
import com.hms.appointment.repository.DoctorProfileRepository;
import com.hms.appointment.repository.DoctorScheduleRepository;
import com.hms.auth.domain.User;
import com.hms.auth.repository.UserRepository;
import com.hms.billing.domain.PayerTariff;
import com.hms.billing.domain.ServiceCatalog;
import com.hms.billing.repository.PayerTariffRepository;
import com.hms.billing.repository.ServiceCatalogRepository;
import com.hms.clinical.domain.Bed;
import com.hms.clinical.domain.Ward;
import com.hms.clinical.repository.BedRepository;
import com.hms.clinical.repository.WardRepository;
import com.hms.lab.domain.LabTest;
import com.hms.lab.domain.LabTestParameter;
import com.hms.lab.repository.LabTestParameterRepository;
import com.hms.lab.repository.LabTestRepository;
import com.hms.patient.domain.Patient;
import com.hms.patient.domain.PatientConsent;
import com.hms.patient.dto.PatientDtos;
import com.hms.patient.service.PatientService;
import com.hms.pharmacy.domain.Drug;
import com.hms.pharmacy.domain.DrugBatch;
import com.hms.pharmacy.repository.DrugBatchRepository;
import com.hms.pharmacy.repository.DrugRepository;
import com.hms.shared.context.CurrentUser;
import com.hms.shared.context.TenantContext;
import com.hms.tenant.domain.Branch;
import com.hms.tenant.domain.Department;
import com.hms.tenant.domain.Organization;
import com.hms.tenant.repository.BranchRepository;
import com.hms.tenant.repository.DepartmentRepository;
import com.hms.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@Profile("dev")
@Order(2)
@RequiredArgsConstructor
public class HospitalDemoDataSeeder implements CommandLineRunner {

    private final OrganizationRepository orgRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final DrugRepository drugRepository;
    private final DrugBatchRepository batchRepository;
    private final LabTestRepository labTestRepository;
    private final LabTestParameterRepository labParamRepository;
    private final PayerTariffRepository tariffRepository;
    private final ServiceCatalogRepository serviceCatalogRepository;
    private final PatientService patientService;

    @Override
    @Transactional
    public void run(String... args) {
        Organization org = orgRepository.findByCodeIgnoreCaseAndDeletedAtIsNull("SAHYADRI").orElse(null);
        if (org == null) return;

        Branch branch = branchRepository.findByOrgIdAndDeletedAtIsNull(org.getId()).stream().findFirst().orElse(null);
        if (branch == null) return;

        if (!departmentRepository.findByOrgIdAndBranchIdAndDeletedAtIsNullOrderByNameAsc(org.getId(), branch.getId()).isEmpty()) {
            return;
        }

        User admin = userRepository.findByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(org.getId(), "admin").orElseThrow();
        User doctorUser = userRepository.findByOrgIdAndUsernameIgnoreCaseAndDeletedAtIsNull(org.getId(), "dr.deshmukh").orElseThrow();

        TenantContext.setCurrentUser(new CurrentUser(
                admin.getId(), UUID.fromString(admin.getPublicId()), org.getId(), branch.getId(),
                Set.of(branch.getId()), Set.of("HOSPITAL_ADMIN"), Set.of(), "en"
        ));

        try {
            Department genMed = saveDept(org.getId(), branch.getId(), "GENMED", "General Medicine");
            saveDept(org.getId(), branch.getId(), "ORTHO", "Orthopedics");
            saveDept(org.getId(), branch.getId(), "PEDIA", "Pediatrics");

            DoctorProfile doc = new DoctorProfile();
            doc.setOrgId(org.getId());
            doc.setUserId(doctorUser.getId());
            doc.setDepartmentId(genMed.getId());
            doc.setRegistrationCouncil("MMC");
            doc.setRegistrationNumber("MMC-2016-08421");
            doc.setQualification("MBBS, MD (General Medicine)");
            doc.setSpecialization("Internal Medicine & Diabetology");
            doc.setDefaultSlotMinutes(15);
            doc.setConsultationFee(new BigDecimal("600.00"));
            doc.setFollowupFee(new BigDecimal("300.00"));
            doc = doctorProfileRepository.save(doc);

            for (int dow = 1; dow <= 6; dow++) {
                DoctorSchedule sched = new DoctorSchedule();
                sched.setOrgId(org.getId());
                sched.setBranchId(branch.getId());
                sched.setDoctorId(doc.getId());
                sched.setDayOfWeek(dow);
                sched.setStartTime(LocalTime.of(9, 0));
                sched.setEndTime(LocalTime.of(17, 0));
                sched.setSlotDurationMinutes(15);
                scheduleRepository.save(sched);
            }

            Ward generalWard = saveWard(org.getId(), branch.getId(), "GEN-A", "General Ward A", Ward.WardType.GENERAL, "2nd Floor", new BigDecimal("1800.00"), false);
            Ward icuWard = saveWard(org.getId(), branch.getId(), "ICU-1", "Intensive Care Unit", Ward.WardType.ICU, "1st Floor", new BigDecimal("7500.00"), true);
            saveBeds(org.getId(), branch.getId(), generalWard.getId(), "GW-", 4);
            saveBeds(org.getId(), branch.getId(), icuWard.getId(), "ICU-", 3);

            seedDrug(org.getId(), branch.getId(), "MED-DOLO650", "Dolo 650mg", "Paracetamol 650mg", Drug.DosageForm.TABLET, Drug.ScheduleCategory.OTC, "3004", new BigDecimal("12.00"), "DL2608A", LocalDate.now().plusMonths(18), new BigDecimal("2.10"), new BigDecimal("3.00"), 240);
            seedDrug(org.getId(), branch.getId(), "MED-AUG625", "Augmentin 625 Duo", "Amoxicillin 500mg + Clavulanic Acid 125mg", Drug.DosageForm.TABLET, Drug.ScheduleCategory.H1, "3004", new BigDecimal("12.00"), "AUG2611", LocalDate.now().plusMonths(14), new BigDecimal("16.00"), new BigDecimal("22.00"), 120);
            seedDrug(org.getId(), branch.getId(), "MED-PAND", "Pan-D Capsule", "Pantoprazole 40mg + Domperidone 30mg", Drug.DosageForm.CAPSULE, Drug.ScheduleCategory.H, "3004", new BigDecimal("12.00"), "PND2605", LocalDate.now().plusMonths(10), new BigDecimal("14.00"), new BigDecimal("19.50"), 180);
            seedDrug(org.getId(), branch.getId(), "MED-AZI500", "Azithral 500", "Azithromycin 500mg", Drug.DosageForm.TABLET, Drug.ScheduleCategory.H1, "3004", new BigDecimal("12.00"), "AZ2604", LocalDate.now().plusDays(45), new BigDecimal("19.00"), new BigDecimal("25.00"), 60);

            LabTest cbc = saveLabTest(org.getId(), "CBC", "Complete Blood Count (CBC)", "Hematology", LabTest.SampleType.BLOOD_EDTA, 4, new BigDecimal("450.00"));
            saveLabParam(org.getId(), cbc.getId(), "HB", "Hemoglobin", "g/dL", "13.0 - 17.0", "12.0 - 15.5", new BigDecimal("7.0"), new BigDecimal("20.0"), 1);
            saveLabParam(org.getId(), cbc.getId(), "WBC", "Total WBC Count", "cells/mcL", "4000 - 11000", "4000 - 11000", new BigDecimal("2000"), new BigDecimal("25000"), 2);
            saveLabParam(org.getId(), cbc.getId(), "PLT", "Platelet Count", "lakh/mcL", "1.5 - 4.5", "1.5 - 4.5", new BigDecimal("0.5"), new BigDecimal("8.0"), 3);

            LabTest fbs = saveLabTest(org.getId(), "FBS", "Fasting Blood Sugar", "Biochemistry", LabTest.SampleType.BLOOD_FLUORIDE, 2, new BigDecimal("150.00"));
            saveLabParam(org.getId(), fbs.getId(), "GLU_F", "Glucose (Fasting)", "mg/dL", "70 - 100", "70 - 100", new BigDecimal("50"), new BigDecimal("300"), 1);

            saveTariff(org.getId(), "CASH", "Standard Self-Pay", PayerTariff.PayerType.SELF_PAY, true);
            saveTariff(org.getId(), "STAR_TPA", "Star Health TPA", PayerTariff.PayerType.INSURANCE_TPA, false);

            saveService(org.getId(), "OPD_CONS", "OPD Specialist Consultation", ServiceCatalog.Category.CONSULTATION, "999312", new BigDecimal("600.00"), BigDecimal.ZERO);
            saveService(org.getId(), "ECG_12", "12-Lead ECG", ServiceCatalog.Category.PROCEDURE, "999316", new BigDecimal("350.00"), BigDecimal.ZERO);
            saveService(org.getId(), "LAB_CBC", "Complete Blood Count (CBC)", ServiceCatalog.Category.LAB, "999316", new BigDecimal("450.00"), BigDecimal.ZERO);
            saveService(org.getId(), "COS_PRP", "Dermatology PRP Session", ServiceCatalog.Category.PROCEDURE, "999722", new BigDecimal("4000.00"), new BigDecimal("18.00"));

            patientService.register(new PatientDtos.RegisterPatientRequest(
                    "Aarti", null, "Kulkarni", LocalDate.of(1991, 6, 18), null,
                    Patient.Gender.FEMALE, Patient.BloodGroup.O_POS, "9823012345",
                    "aarti.k@example.in", "Kothrud", "Pune", "Maharashtra", "411038",
                    "Suresh Kulkarni", "9823012346", "Spouse", "Penicillin", "Hypothyroidism",
                    "aarti.kulkarni@abdm", "mr",
                    List.of(new PatientDtos.ConsentItemRequest(
                            PatientConsent.Purpose.TREATMENT_CARE, "v1.2", true, PatientConsent.CaptureChannel.RECEPTION_TABLET))
            ));
            patientService.register(new PatientDtos.RegisterPatientRequest(
                    "Rajesh", null, "Patil", LocalDate.of(1978, 11, 4), null,
                    Patient.Gender.MALE, Patient.BloodGroup.B_POS, "9850011223",
                    null, "Shivajinagar", "Pune", "Maharashtra", "411005",
                    null, null, null, null, "Type 2 Diabetes",
                    null, "hi",
                    List.of(new PatientDtos.ConsentItemRequest(
                            PatientConsent.Purpose.TREATMENT_CARE, "v1.2", true, PatientConsent.CaptureChannel.RECEPTION_TABLET))
            ));

            log.info("Seeded operational demo data (departments, doctor schedule, wards/beds, drugs/batches, lab tests, tariffs, patients).");
        } finally {
            TenantContext.clear();
        }
    }

    private Department saveDept(Long orgId, Long branchId, String code, String name) {
        Department d = new Department();
        d.setOrgId(orgId);
        d.setBranchId(branchId);
        d.setCode(code);
        d.setName(name);
        return departmentRepository.save(d);
    }

    private Ward saveWard(Long orgId, Long branchId, String code, String name, Ward.WardType type, String floor, BigDecimal charge, boolean icu) {
        Ward w = new Ward();
        w.setOrgId(orgId);
        w.setBranchId(branchId);
        w.setCode(code);
        w.setName(name);
        w.setWardType(type);
        w.setFloorLabel(floor);
        w.setDailyBedCharge(charge);
        w.setDailyNursingCharge(new BigDecimal("500.00"));
        w.setIcu(icu);
        return wardRepository.save(w);
    }

    private void saveBeds(Long orgId, Long branchId, Long wardId, String prefix, int count) {
        for (int i = 1; i <= count; i++) {
            Bed b = new Bed();
            b.setOrgId(orgId);
            b.setBranchId(branchId);
            b.setWardId(wardId);
            b.setBedNumber(prefix + String.format("%02d", i));
            bedRepository.save(b);
        }
    }

    private void seedDrug(Long orgId, Long branchId, String sku, String brand, String generic, Drug.DosageForm form,
                          Drug.ScheduleCategory sched, String hsn, BigDecimal gst, String batchNo, LocalDate exp,
                          BigDecimal cost, BigDecimal mrp, int qty) {
        Drug d = new Drug();
        d.setOrgId(orgId);
        d.setSku(sku);
        d.setBrandName(brand);
        d.setGenericComposition(generic);
        d.setDosageForm(form);
        d.setScheduleCategory(sched);
        d.setHsnCode(hsn);
        d.setGstRate(gst);
        d.setReorderLevel(30);
        d = drugRepository.save(d);

        DrugBatch b = new DrugBatch();
        b.setOrgId(orgId);
        b.setBranchId(branchId);
        b.setDrugId(d.getId());
        b.setBatchNumber(batchNo);
        b.setExpiryDate(exp);
        b.setPurchaseRate(cost);
        b.setMrp(mrp);
        b.setSellingPrice(mrp);
        b.setGstRate(gst);
        b.setQtyReceived(qty);
        b.setQtyAvailable(qty);
        batchRepository.save(b);
    }

    private LabTest saveLabTest(Long orgId, String code, String name, String category, LabTest.SampleType sample, int tat, BigDecimal price) {
        LabTest t = new LabTest();
        t.setOrgId(orgId);
        t.setCode(code);
        t.setName(name);
        t.setCategory(category);
        t.setSampleType(sample);
        t.setTurnaroundHours(tat);
        t.setBasePrice(price);
        return labTestRepository.save(t);
    }

    private void saveLabParam(Long orgId, Long testId, String code, String name, String unit, String refM, String refF, BigDecimal cLow, BigDecimal cHigh, int order) {
        LabTestParameter p = new LabTestParameter();
        p.setOrgId(orgId);
        p.setLabTestId(testId);
        p.setParamCode(code);
        p.setParamName(name);
        p.setUnit(unit);
        p.setRefRangeMale(refM);
        p.setRefRangeFemale(refF);
        p.setCriticalLow(cLow);
        p.setCriticalHigh(cHigh);
        p.setDisplayOrder(order);
        labParamRepository.save(p);
    }

    private void saveTariff(Long orgId, String code, String name, PayerTariff.PayerType type, boolean def) {
        PayerTariff t = new PayerTariff();
        t.setOrgId(orgId);
        t.setCode(code);
        t.setName(name);
        t.setPayerType(type);
        t.setDefaultTariff(def);
        tariffRepository.save(t);
    }

    private void saveService(Long orgId, String code, String name, ServiceCatalog.Category cat, String sac, BigDecimal price, BigDecimal gst) {
        ServiceCatalog s = new ServiceCatalog();
        s.setOrgId(orgId);
        s.setCode(code);
        s.setName(name);
        s.setCategory(cat);
        s.setSacHsnCode(sac);
        s.setBasePrice(price);
        s.setGstRate(gst);
        serviceCatalogRepository.save(s);
    }
}
