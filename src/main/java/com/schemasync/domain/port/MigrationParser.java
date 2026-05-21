package com.schemasync.domain.port;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;

/**
 * Port (interface) for parsing a SQL migration and producing a risk analysis.
 * <p>
 * Implementations live in the {@code infrastructure} layer (e.g., {@code SqlMigrationParser}).
 * The {@code domain} layer MUST NOT import any concrete implementation or framework (JSQLParser, etc.).
 * <p>
 * This interface is intentionally minimal — it defines the contract,
 * not the mechanism.
 */
public interface MigrationParser {

    /**
     * Parses the SQL script contained in the given {@link Migration} and returns
     * a {@link MigrationAnalysis} with any risk violations found.
     *
     * @param migration the migration to analyse; must not be {@code null}
     * @param rowCount  estimated number of rows in the affected table(s)
     * @return analysis result, never {@code null}; violations list is empty if the migration is safe
     * @throws MigrationParseException if the SQL cannot be parsed
     */
    MigrationAnalysis parse(Migration migration, long rowCount);
}
