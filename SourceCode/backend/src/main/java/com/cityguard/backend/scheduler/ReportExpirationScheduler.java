package com.cityguard.backend.scheduler;

import com.cityguard.backend.enums.ReportStatus;
import com.cityguard.backend.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Scheduler tự động chuyển các report hết hạn sang trạng thái EXPIRED (FR-LIFE-02).
 * Chạy mỗi 60 giây để cập nhật các bản ghi trong DB.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportExpirationScheduler {

    private final ReportRepository reportRepository;

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void expireOverdueReports() {
        OffsetDateTime now = OffsetDateTime.now();
        List<ReportStatus> expirableStatuses = List.of(ReportStatus.PENDING_VERIFY, ReportStatus.ACTIVE);

        int count = reportRepository.bulkExpireReports(expirableStatuses, ReportStatus.EXPIRED, now);
        if (count > 0) {
            log.info("[Scheduler] Đã chuyển {} báo cáo hết hạn sang trạng thái EXPIRED lúc {}", count, now);
        }
    }
}

