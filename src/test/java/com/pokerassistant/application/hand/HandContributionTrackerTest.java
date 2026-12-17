
package com.pokerassistant.application.hand;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HandContributionTrackerTest {

    @Test
    void shouldRegisterContributionForPlayer() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, 100);

        assertThat(tracker.getContribution(1)).isEqualTo(100);
        assertThat(tracker.getTotalContributions()).isEqualTo(100);
    }

    @Test
    void shouldAccumulateMultipleContributionsForSamePlayer() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, 100);
        tracker.registerContribution(1, 200);

        assertThat(tracker.getContribution(1)).isEqualTo(300);
    }

    @Test
    void shouldKeepContributionsSeparatedBySeat() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, 100);
        tracker.registerContribution(2, 200);

        assertThat(tracker.getContributions())
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(1, 100L, 2, 200L)
                );

        assertThat(tracker.getTotalContributions()).isEqualTo(300);
    }

    @Test
    void shouldReturnZeroForSeatWithoutContributions() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        assertThat(tracker.getContribution(5)).isZero();
    }

    @Test
    void shouldRejectInvalidSeatNumber() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        assertThatThrownBy(() ->
                tracker.registerContribution(0, 100)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectZeroContribution() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        assertThatThrownBy(() ->
                tracker.registerContribution(1, 0)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNegativeContribution() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        assertThatThrownBy(() ->
                tracker.registerContribution(1, -10)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldReturnImmutableContributionSnapshot() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, 100);

        assertThatThrownBy(() ->
                tracker.getContributions().put(2, 200L)
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldReconstituteCumulativeContributionsWithoutDoubleCounting() {
        HandContributionTracker tracker =
                HandContributionTracker.reconstitute(Map.of(1, 125L, 2, 250L));

        assertThat(tracker.getContribution(1)).isEqualTo(125);
        assertThat(tracker.getContribution(2)).isEqualTo(250);
        assertThat(tracker.getTotalContributions()).isEqualTo(375);
    }

    @Test
    void shouldRejectInvalidPersistedContributions() {
        assertThatThrownBy(() ->
                HandContributionTracker.reconstitute(Map.of(0, 100L))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldClearAllContributions() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, 100);
        tracker.registerContribution(2, 200);

        tracker.clear();

        assertThat(tracker.getContributions()).isEmpty();
        assertThat(tracker.getTotalContributions()).isZero();
    }

    @Test
    void shouldDetectLongOverflow() {
        HandContributionTracker tracker =
                new HandContributionTracker();

        tracker.registerContribution(1, Long.MAX_VALUE);

        assertThatThrownBy(() ->
                tracker.registerContribution(1, 1)
        ).isInstanceOf(ArithmeticException.class);
    }
}
