package com.schemasync.application.service;

import com.schemasync.application.port.OperationType;

/**
 * Heuristically estimates the time (in milliseconds) an operation might lock the database.
 * <p>
 * This is based on standard PostgreSQL behaviour thresholds.
 * For example, rewriting a table (ALTER TYPE) or adding a NOT NULL constraint on a large table
 * requires a full table scan and rewrite, which holds an ACCESS EXCLUSIVE lock.
 */
public class LockTimeEstimator {

    // Conservative heuristic estimates in milliseconds
    private static final long MS_PER_10K_ROWS_FULL_REWRITE = 1500L;
    private static final long MS_PER_10K_ROWS_SEQ_SCAN = 500L;
    
    // Constant locks
    private static final long FAST_METADATA_LOCK_MS = 10L;

    /**
     * Estimates the lock time for a given operation on a table with {@code rowCount} rows.
     *
     * @param type     The type of operation
     * @param rowCount The estimated number of rows in the table
     * @return Estimated lock time in milliseconds
     */
    public long estimate(OperationType type, long rowCount) {
        if (rowCount < 0) {
            rowCount = 0;
        }

        return switch (type) {
            case DROP_TABLE, DROP_COLUMN, TRUNCATE, RENAME -> {
                // These are fast metadata changes but require ACCESS EXCLUSIVE locks
                // We return a small positive lock time to indicate they do lock.
                yield FAST_METADATA_LOCK_MS;
            }
            case ALTER_TYPE -> {
                // Changing type usually rewrites the whole table
                long units = (rowCount / 10_000) + 1;
                yield units * MS_PER_10K_ROWS_FULL_REWRITE;
            }
            case SET_NOT_NULL -> {
                // Requires a sequential scan to verify existing rows
                long units = (rowCount / 10_000) + 1;
                yield units * MS_PER_10K_ROWS_SEQ_SCAN;
            }
            case CREATE_INDEX_NON_CONCURRENT -> {
                // Creates index locking the table against writes (SHARE lock)
                long units = (rowCount / 10_000) + 1;
                yield units * MS_PER_10K_ROWS_FULL_REWRITE;
            }
        };
    }
}
