package edu.zjut.studyroom.reservation.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GeoUtilsTest {

    @Test
    void samePointHasZeroDistance() {
        assertThat(GeoUtils.haversineMeters(30.23, 120.14, 30.23, 120.14)).isZero();
    }

    @Test
    void oneHundredthDegreeOfLatitudeIsAboutOnePointElevenKilometers() {
        double distance = GeoUtils.haversineMeters(30.23, 120.14, 30.24, 120.14);
        assertThat(distance).isBetween(1_110.0, 1_113.0);
    }

    @Test
    void accuracyMustBePresentNonNegativeAndWithinLimit() {
        assertThat(GeoUtils.isAccuracyAcceptable(null, 100)).isFalse();
        assertThat(GeoUtils.isAccuracyAcceptable(-1.0, 100)).isFalse();
        assertThat(GeoUtils.isAccuracyAcceptable(100.0, 100)).isTrue();
        assertThat(GeoUtils.isAccuracyAcceptable(100.01, 100)).isFalse();
    }
}
