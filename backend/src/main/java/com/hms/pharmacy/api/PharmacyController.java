package com.hms.pharmacy.api;

import com.hms.pharmacy.dto.PharmacyDtos.*;
import com.hms.pharmacy.service.PharmacyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pharmacy")
@RequiredArgsConstructor
public class PharmacyController {

    private final PharmacyService pharmacyService;

    @GetMapping("/drugs")
    @PreAuthorize("hasAuthority('PHARM_READ')")
    public ResponseEntity<List<DrugDto>> listDrugs(@RequestParam(defaultValue = "") String q) {
        return ResponseEntity.ok(pharmacyService.listDrugs(q));
    }

    @PostMapping("/drugs")
    @PreAuthorize("hasAuthority('PHARM_WRITE')")
    public ResponseEntity<DrugDto> createDrug(@Valid @RequestBody CreateDrugRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.createDrug(request));
    }

    @PostMapping("/grn")
    @PreAuthorize("hasAuthority('PHARM_WRITE')")
    public ResponseEntity<BatchStockDto> receiveBatch(@Valid @RequestBody ReceiveBatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.receiveBatch(request));
    }

    @GetMapping("/batches/stock")
    @PreAuthorize("hasAuthority('PHARM_READ')")
    public ResponseEntity<List<BatchStockDto>> listBatchStock() {
        return ResponseEntity.ok(pharmacyService.listBatchStock());
    }

    @PostMapping("/dispenses")
    @PreAuthorize("hasAuthority('PHARM_DISPENSE')")
    public ResponseEntity<DispenseResponse> dispense(@Valid @RequestBody DispenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.dispenseFefo(request));
    }

    @GetMapping("/reports/schedule-h1")
    @PreAuthorize("hasAuthority('PHARM_READ')")
    public ResponseEntity<List<ScheduleH1EntryDto>> getScheduleH1Register() {
        return ResponseEntity.ok(pharmacyService.getScheduleH1Register());
    }
}
