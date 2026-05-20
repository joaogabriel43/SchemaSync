package com.schemasync.domain.model;

/**
 * Classifies the risk level of a SQL migration violation.
 *
 * <ul>
 *   <li>{@link #BREAKING} — operation is destructive and cannot be reversed without data loss
 *       (e.g., DROP TABLE, DROP COLUMN).</li>
 *   <li>{@link #WARNING} — operation is potentially dangerous but reversible in some contexts
 *       (e.g., TRUNCATE).</li>
 *   <li>{@link #INFO} — informational observation, no immediate risk.</li>
 * </ul>
 */
public enum Severity {

    /**
     * Irreversible destructive operation — causes data loss if applied.
     * Examples: DROP TABLE, DROP COLUMN.
     */
    BREAKING,

    /**
     * Potentially dangerous but not always irreversible.
     * Examples: TRUNCATE TABLE (removes all rows, can be wrapped in transaction).
     */
    WARNING,

    /**
     * Informational only — no data loss risk.
     */
    INFO
}
