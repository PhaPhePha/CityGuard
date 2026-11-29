package com.cityguard.backend.repository;

import com.cityguard.backend.entity.ReportVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReportVoteRepository extends JpaRepository<ReportVote, Long> {
    Optional<ReportVote> findByReportIdAndUserId(Long reportId, Long userId);
    long countByReportIdAndVoteType(Long reportId, String voteType);
    long countByUserIdAndVoteType(Long userId, String voteType);
    List<ReportVote> findByUserIdAndReportIdIn(Long userId, List<Long> reportIds);
    void deleteByReportId(Long reportId);

    @Query("""
        SELECT v FROM ReportVote v
        LEFT JOIN FETCH v.report r
        LEFT JOIN FETCH r.category
        LEFT JOIN FETCH r.reportMetrics
        LEFT JOIN FETCH r.user
        WHERE v.user.id = :userId AND v.voteType = :voteType
        ORDER BY v.updatedAt DESC
    """)
    List<ReportVote> findByUserIdAndVoteTypeWithDetails(
            @Param("userId") Long userId,
            @Param("voteType") String voteType
    );
}
