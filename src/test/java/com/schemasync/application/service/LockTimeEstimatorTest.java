package com.schemasync.application.service;

import com.schemasync.application.port.OperationType;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.LongRange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LockTimeEstimator")
class LockTimeEstimatorTest {

    private final LockTimeEstimator estimator = new LockTimeEstimator();

    @Test
    @DisplayName("Fast metadata operations return a small positive lock time")
    void fastOperationsReturnSmallPositiveLockTime() {
        assertThat(estimator.estimate(OperationType.DROP_TABLE, 1000)).isEqualTo(10L);
        assertThat(estimator.estimate(OperationType.DROP_COLUMN, 5000)).isEqualTo(10L);
        assertThat(estimator.estimate(OperationType.TRUNCATE, 1000000)).isEqualTo(10L);
        assertThat(estimator.estimate(OperationType.RENAME, 0)).isEqualTo(10L);
    }

    @Test
    @DisplayName("Negative rowCount is treated as zero")
    void negativeRowCountTreatedAsZero() {
        long negativeCountTime = estimator.estimate(OperationType.ALTER_TYPE, -5000);
        long zeroCountTime = estimator.estimate(OperationType.ALTER_TYPE, 0);
        assertThat(negativeCountTime).isEqualTo(zeroCountTime);
    }

    @Property
    void anyPositiveRowCountAlwaysProducesPositiveLockTime(
            @ForAll OperationType type,
            @ForAll @LongRange(min = 0, max = 10_000_000) long rowCount
    ) {
        long lockTime = estimator.estimate(type, rowCount);
        assertThat(lockTime).isPositive();
    }
}
