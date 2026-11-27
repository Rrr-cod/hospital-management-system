package com.hms.pharmacy.repository;

import com.hms.pharmacy.domain.DrugBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DrugBatchRepository extends JpaRepository<DrugBatch, Long> {

    List<DrugBatch> findByOrgIdAndBranchIdAndDrugIdAndQtyAvailableGreaterThanAndExpiryDateAfterOrderByExpiryDateAsc(
            Long orgId, Long branchId, Long drugId, int minQty, LocalDate today);

    List<DrugBatch> findByOrgIdAndBranchIdOrderByExpiryDateAsc(Long orgId, Long branchId);

    @Modifying
    @Query("UPDATE DrugBatch b SET b.qtyAvailable = b.qtyAvailable - :qty WHERE b.id = :batchId AND b.orgId = :orgId AND b.qtyAvailable >= :qty")
    int decrementStockAtomically(@Param("batchId") Long batchId, @Param("orgId") Long orgId, @Param("qty") int qty);
}
