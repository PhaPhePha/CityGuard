package com.cityguard.backend.service;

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
 * Tác vụ định kỳ chuyển trạng thái các báo cáo đã quá expires_at sang EXPIRED.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportExpirationScheduler {

    private static final List<ReportStatus> EXPIRABLE_STATUSES =
            List.of(ReportStatus.PENDING_VERIFY, ReportStatus.ACTIVE);

    private final ReportRepository reportRepository;

    @Scheduled(fixedDelayString = "${cityguard.reports.expire-check-ms:60000}")
    @Transactional
    public void expireElapsedReports() {
        int updated = reportRepository.expireElapsedReports(EXPIRABLE_STATUSES, OffsetDateTime.now());
        if (updated > 0) {
            log.info("Đã tự động chuyển {} báo cáo quá hạn sang trạng thái EXPIRED", updated);
        }
    }
}
