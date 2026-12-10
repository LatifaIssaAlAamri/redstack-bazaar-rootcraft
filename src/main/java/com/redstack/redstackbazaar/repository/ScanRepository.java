package com.redstack.redstackbazaar.repository;

import com.redstack.redstackbazaar.model.ScanRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.List;

public interface ScanRepository extends JpaRepository<ScanRecord, UUID> {
    List<ScanRecord> findAllByOrderByTimestampDesc();
}
