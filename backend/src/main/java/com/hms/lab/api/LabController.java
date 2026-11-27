package com.hms.lab.api;

import com.hms.lab.dto.LabDtos.*;
import com.hms.lab.service.LabService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lab")
@RequiredArgsConstructor
public class LabController {

    private final LabService labService;

    @GetMapping("/tests")
    @PreAuthorize("hasAuthority('LAB_READ')")
    public ResponseEntity<List<LabTestDto>> listTests() {
        return ResponseEntity.ok(labService.listTests());
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAuthority('LAB_ORDER')")
    public ResponseEntity<LabOrderDto> createOrder(@Valid @RequestBody CreateLabOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(labService.createOrder(request));
    }

    @GetMapping("/worklist")
    @PreAuthorize("hasAuthority('LAB_READ')")
    public ResponseEntity<List<LabOrderDto>> listWorklist() {
        return ResponseEntity.ok(labService.listWorklist());
    }

    @PostMapping("/order-items/{itemPublicId}/collect-sample")
    @PreAuthorize("hasAuthority('LAB_PROCESS')")
    public ResponseEntity<LabOrderItemDto> collectSample(
            @PathVariable String itemPublicId,
            @RequestParam(required = false) String barcode
    ) {
        return ResponseEntity.ok(labService.collectSample(itemPublicId, barcode));
    }

    @PutMapping("/order-items/{itemPublicId}/results")
    @PreAuthorize("hasAuthority('LAB_PROCESS')")
    public ResponseEntity<LabOrderItemDto> enterResults(
            @PathVariable String itemPublicId,
            @Valid @RequestBody EnterResultsRequest request
    ) {
        return ResponseEntity.ok(labService.enterResults(itemPublicId, request));
    }

    @PostMapping("/order-items/{itemPublicId}/verify")
    @PreAuthorize("hasAuthority('LAB_VERIFY')")
    public ResponseEntity<LabOrderItemDto> verify(@PathVariable String itemPublicId) {
        return ResponseEntity.ok(labService.verifyItem(itemPublicId));
    }

    @GetMapping("/order-items/{itemPublicId}/report-pdf")
    @PreAuthorize("hasAuthority('LAB_READ')")
    public ResponseEntity<byte[]> reportPdf(@PathVariable String itemPublicId) {
        byte[] pdf = labService.generateReportPdf(itemPublicId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"lab-report-" + itemPublicId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
