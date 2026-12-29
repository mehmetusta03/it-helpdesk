package com.ithelpdesk.tdd;

import com.ithelpdesk.model.ServiceRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD Cycle #4 — ReopenCount Entity Behavior (Ruhi Ensar Baştopçu)
 *
 * RED:   Test expects ServiceRequest to have reopenCount field with increment method
 * GREEN: Added reopenCount field with getter/setter/increment to ServiceRequest entity
 * REFACTOR: Default value set at field level, increment encapsulated
 */
@DisplayName("TDD #4: ServiceRequest reopenCount entity behavior")
class ReopenCountEntityTest {

    @Test
    @DisplayName("RED → New request should have reopenCount = 0")
    void newRequest_shouldHaveZeroReopenCount() {
        ServiceRequest req = new ServiceRequest();
        assertEquals(0, req.getReopenCount());
    }

    @Test
    @DisplayName("GREEN → incrementReopenCount should increase by 1")
    void incrementReopenCount_shouldIncreaseByOne() {
        ServiceRequest req = new ServiceRequest();
        req.incrementReopenCount();
        assertEquals(1, req.getReopenCount());
    }

    @Test
    @DisplayName("GREEN → Multiple increments should accumulate")
    void multipleIncrements_shouldAccumulate() {
        ServiceRequest req = new ServiceRequest();
        req.incrementReopenCount();
        req.incrementReopenCount();
        req.incrementReopenCount();
        assertEquals(3, req.getReopenCount());
    }

    @Test
    @DisplayName("REFACTOR → setReopenCount should set exact value")
    void setReopenCount_shouldSetExactValue() {
        ServiceRequest req = new ServiceRequest();
        req.setReopenCount(5);
        assertEquals(5, req.getReopenCount());
    }
}
