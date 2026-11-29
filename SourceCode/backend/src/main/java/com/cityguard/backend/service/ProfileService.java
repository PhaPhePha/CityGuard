package com.cityguard.backend.service;

import com.cityguard.backend.dto.common.PageResponse;
import com.cityguard.backend.dto.report.ReportResponse;
import com.cityguard.backend.dto.user.UserProfileSummaryResponse;
import com.cityguard.backend.enums.ReportStatus;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/**
 * Interface nghiệp vụ quản lý thông tin hồ sơ và báo cáo cá nhân (WBS Task 4.6.1).
 */
public interface ProfileService {
    PageResponse<ReportResponse> getMyReports(ReportStatus status, int page, int size);
    List<ReportResponse> getMyVotes(String voteType);
    UserProfileSummaryResponse getProfileSummary();
    UserProfileSummaryResponse updateAvatar(MultipartFile file);
}

