package com.banking.system.repository;

import com.banking.system.dto.AuditLogResponse;
import com.banking.system.dto.AuditStatisticsResponse;
import com.banking.system.entity.TransactionAudit;
import com.banking.system.enums.TransactionType;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TransactionAuditRepository extends JpaRepository<TransactionAudit, Long> {

    String PROJECTION = """
            select new com.banking.system.dto.AuditLogResponse(
                a.auditId, t.transactionId, t.transactionType, a.action, a.details,
                a.createdAt, a.threadName, a.durationMs)
            from TransactionAudit a join a.transaction t
            """;

    String FILTERED = PROJECTION + """
            where (:type is null or t.transactionType = :type)
              and (:start is null or a.createdAt >= :start)
              and (:end is null or a.createdAt < :end)
              and (:term is null or cast(a.auditId as string) = :term
                   or locate(:term, lower(t.transactionId)) > 0
                   or locate(:term, lower(a.action)) > 0
                   or locate(:term, lower(a.details)) > 0
                   or locate(:term, lower(a.threadName)) > 0)
            """;
    @Query(FILTERED)
    Slice<AuditLogResponse> browse(String term, TransactionType type, LocalDateTime start,
                                   LocalDateTime end, Pageable pageable);

    @Query(FILTERED)
    Page<AuditLogResponse> search(String term, TransactionType type, LocalDateTime start,
                                  LocalDateTime end, Pageable pageable);

    @Query(PROJECTION + "where a.auditId = :id")
    Optional<AuditLogResponse> findLogById(long id);

    @Query("""
            select new com.banking.system.dto.AuditStatisticsResponse(count(a),
                count(case when a.createdAt >= :start and a.createdAt < :end then 1 end))
            from TransactionAudit a
            """)
    AuditStatisticsResponse statistics(LocalDateTime start, LocalDateTime end);
}
