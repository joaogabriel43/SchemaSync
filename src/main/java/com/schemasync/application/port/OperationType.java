package com.schemasync.application.port;

/**
 * Categorizes the type of SQL operation detected during migration parsing.
 * Used primarily for estimating lock times and risk thresholds.
 */
public enum OperationType {
    DROP_TABLE,
    DROP_COLUMN,
    TRUNCATE,
    ALTER_TYPE,
    SET_NOT_NULL,
    CREATE_INDEX_NON_CONCURRENT,
    RENAME
}
