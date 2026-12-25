package com.attendance.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceSimilarityServiceTest {

    private final FaceSimilarityService service = new FaceSimilarityService(0.65, 0.78);

    @Test
    void cosineSimilarity_identicalVectors_shouldReturnOne() {
        double[] v = new double[512];
        for (int i = 0; i < 512; i++) {
            v[i] = 1.0 / Math.sqrt(512.0);
        }
        double score = service.cosineSimilarity(v, v);
        assertEquals(1.0, score, 1e-6);
    }

    @Test
    void cosineSimilarity_orthogonalVectors_shouldReturnZero() {
        double[] a = new double[512];
        double[] b = new double[512];
        a[0] = 1.0;
        b[1] = 1.0;
        double score = service.cosineSimilarity(a, b);
        assertEquals(0.0, score, 1e-6);
    }

    @Test
    void thresholds_shouldMatchConfiguredValues() {
        assertTrue(service.isRecognized(0.65));
        assertFalse(service.isRecognized(0.6499));
        assertTrue(service.isDuplicate(0.78));
        assertFalse(service.isDuplicate(0.7799));
    }
}