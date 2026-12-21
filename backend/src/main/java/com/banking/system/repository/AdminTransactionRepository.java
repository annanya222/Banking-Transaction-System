package com.banking.system.repository;

import com.banking.system.dto.TransactionRow;
import com.banking.system.enums.TransactionStatus;
import com.banking.system.enums.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class AdminTransactionRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "createdAt", "timestamp", "transactionId", "transaction_id",
            "transactionType", "type", "amount", "amount", "status", "status");

    public static boolean supportsSort(String field) {
        return SORT_COLUMNS.containsKey(field);
    }

    private static final String IDS = """
            and (:transactionId is null or transaction_id = :transactionId)
            and (:accountId is null or source_account_id = :accountId or destination_account_id = :accountId)
            """;
    private static final String BANK = """
            from bank_transactions
            where (:type is null or transaction_type = :type)
              and (:status is null or status = :status)
            """ + IDS;
    private static final String ATTEMPTS = """
            from failed_transactions
            where outcome in ('FAILED','REJECTED') and (:status is null or outcome = :status)
            """ + IDS;

    private static final String TRANSACTIONS = """
            select transaction_id, transaction_type as type, amount, status,
                   source_account_id as source_account, destination_account_id as destination_account,
                   created_at as timestamp, null as failure_id
            """ + BANK;
    private static final String FAILURES = """
            select transaction_id, null as type, null as amount, outcome as status,
                   source_account_id as source_account, destination_account_id as destination_account,
                   failed_at as timestamp, failure_id
            """ + ATTEMPTS;

    private static boolean includeAttempts(TransactionType type, TransactionStatus status) {
        return type == null && (status == null || status == TransactionStatus.FAILED
                || status == TransactionStatus.REJECTED);
    }

    private static MapSqlParameterSource params(TransactionType type, TransactionStatus status,
                                                 String transactionId, String accountId) {
        return new MapSqlParameterSource()
                .addValue("type", type == null ? null : type.name())
                .addValue("status", status == null ? null : status.name())
                .addValue("transactionId", transactionId).addValue("accountId", accountId);
    }

    public long countTransactions(TransactionType type, TransactionStatus status, String id, String account) {
        String sql = "select (select count(*) " + BANK + ")";
        if (includeAttempts(type, status)) {
            sql += " + (select count(*) " + ATTEMPTS + ")";
        }
        return jdbc.queryForObject(sql, params(type, status, id, account), Long.class);
    }

    public Slice<TransactionRow> browseTransactions(TransactionType type, TransactionStatus status,
                                                     String id, String account, Pageable page) {
        var order = page.getSort().iterator().next();
        String column = SORT_COLUMNS.get(order.getProperty());
        String direction = order.isAscending() ? " asc" : " desc";
        String sort = " order by " + column + direction;
        String byId = column.equals("transaction_id") ? "" : ", transaction_id" + direction;
        String byFailure = ", failure_id" + direction;
        String sql = TRANSACTIONS + sort + byId;
        if (includeAttempts(type, status)) {
            // Limit both ordered inputs before merging. Repeated IDs can represent separate attempts.
            sql = "(" + sql + " limit :windowSize) union all ("
                    + FAILURES + sort + byFailure + " limit :windowSize)"
                    + sort + byFailure + byId;
        }
        int size = page.getPageSize();
        var args = params(type, status, id, account)
                .addValue("windowSize", page.getOffset() + size + 1)
                .addValue("offset", page.getOffset()).addValue("limit", size + 1);
        var rows = jdbc.query(sql + " limit :limit offset :offset", args,
                DataClassRowMapper.newInstance(TransactionRow.class));
        return new SliceImpl<>(rows.subList(0, Math.min(size, rows.size())), page, rows.size() > size);
    }
}
