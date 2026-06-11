package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.repository.LockerRepository;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("LockerService Tests")
@Transactional
class LockerServiceTest {

    @Autowired
    private LockerService lockerService;

    @Autowired
    private LockerRepository lockerRepository;

    private List<Locker> availableLockers;

    @BeforeEach
    void setUp() {
        availableLockers = Arrays.asList(
            new Locker("apache-test", 0, 200, 300, 400, Accessibility.NONE, null),
            new Locker("apache-test", 1, 200, 300, 400, Accessibility.NONE, null),
            new Locker("apache-test", 2, 200, 300, 400, Accessibility.NONE, null),
            new Locker("apache-test", 3, 100, 100, 100, Accessibility.NONE, null)
        );
    }

    @Test
    @DisplayName("Should reserve single locker for single package")
    void testReserveLockers_SinglePackage() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-001",
            new String[]{"pkg-001"},
            new int[]{150},
            new int[]{250},
            new int[]{350}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertNotNull(reserved);
        assertEquals(1, reserved.length);
        assertEquals(0, reserved[0].index());
        assertEquals("apache-test", reserved[0].apacheId());
    }

    @Test
    @DisplayName("Should reserve multiple lockers for multiple packages")
    void testReserveLockers_MultiplePackages() {
        CreateLockersReservation request = new CreateLockersReservation(
            3,
            "order-002",
            new String[]{"pkg-001", "pkg-002", "pkg-003"},
            new int[]{150, 150, 150},
            new int[]{250, 250, 250},
            new int[]{350, 350, 350}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertNotNull(reserved);
        assertEquals(3, reserved.length);
        assertEquals(0, reserved[0].index());
        assertEquals(1, reserved[1].index());
        assertEquals(2, reserved[2].index());
    }

    @Test
    @DisplayName("Should throw ConflictException when no locker fits package")
    void testReserveLockers_PackageTooLarge() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-003",
            new String[]{"pkg-001"},
            new int[]{250},  // Width exceeds all lockers
            new int[]{250},
            new int[]{350}
        );

        assertThrows(ConflictException.class, () ->
            lockerService.reserveLockers(request, availableLockers),
            "Should fail because package width exceeds max locker width"
        );
    }

    @Test
    @DisplayName("Should throw ConflictException when insufficient lockers available")
    void testReserveLockers_InsufficientLockers() {
        CreateLockersReservation request = new CreateLockersReservation(
            5,  // Request 5 lockers but only 4 available
            "order-004",
            new String[]{"pkg-001", "pkg-002", "pkg-003", "pkg-004", "pkg-005"},
            new int[]{150, 150, 150, 150, 150},
            new int[]{250, 250, 250, 250, 250},
            new int[]{350, 350, 350, 350, 350}
        );

        assertThrows(ConflictException.class, () ->
            lockerService.reserveLockers(request, availableLockers),
            "Should fail due to insufficient locker count"
        );
    }

    @Test
    @DisplayName("Should not reuse same locker for multiple packages in single reservation")
    void testReserveLockers_NoReuseWithinReservation() {
        CreateLockersReservation request = new CreateLockersReservation(
            2,
            "order-005",
            new String[]{"pkg-001", "pkg-002"},
            new int[]{150, 150},
            new int[]{250, 250},
            new int[]{350, 350}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertEquals(2, reserved.length);
        assertNotEquals(reserved[0].index(), reserved[1].index(),
            "Two packages should not be assigned to the same locker");
    }

    @Test
    @DisplayName("Should reserve small package in any suitable locker")
    void testReserveLockers_SmallPackage() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-006",
            new String[]{"pkg-small"},
            new int[]{50},  // Very small package
            new int[]{50},
            new int[]{50}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertEquals(1, reserved.length);
        assertNotNull(reserved[0]);
    }

    @Test
    @DisplayName("Should handle exact dimension match")
    void testReserveLockers_ExactDimensionMatch() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-007",
            new String[]{"pkg-exact"},
            new int[]{200},  // Exact match for large lockers
            new int[]{300},
            new int[]{400}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertNotNull(reserved);
        assertEquals(1, reserved.length);
        assertTrue(reserved[0].index() >= 0 && reserved[0].index() <= 2);
    }

    @Test
    @DisplayName("Should throw ConflictException when only occupied lockers available")
    void testReserveLockers_AllOccupied() {
        List<Locker> occupiedLockers = Arrays.asList(
            new Locker("apache-test", 0, 200, 300, 400, Accessibility.NONE, "pkg-existing-1"),
            new Locker("apache-test", 1, 200, 300, 400, Accessibility.NONE, "pkg-existing-2")
        );

        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-008",
            new String[]{"pkg-001"},
            new int[]{150},
            new int[]{250},
            new int[]{350}
        );

        assertThrows(ConflictException.class, () ->
            lockerService.reserveLockers(request, occupiedLockers),
            "Should fail because all lockers are occupied"
        );
    }

    @Test
    @DisplayName("Should update package ID for locker")
    void testUpdatePackageId() {
        String apacheId = "apache-update";
        int lockerIndex = 5;
        String packageId = "new-pkg-123";

        assertDoesNotThrow(() ->
            lockerService.updatePackageId(apacheId, lockerIndex, packageId)
        );
    }

    @Test
    @DisplayName("Should retrieve lockers for order")
    void testGetLockersForOrder() {
        String apacheId = "apache-retrieve";
        String orderId = "order-retrieve";

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);

        assertNotNull(lockers);
    }

    @Test
    @DisplayName("Should handle empty locker list for order")
    void testGetLockersForOrder_Empty() {
        String apacheId = "apache-empty";
        String orderId = "order-nonexistent";

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);

        assertNotNull(lockers);
        assertTrue(lockers.isEmpty());
    }

    @Test
    @DisplayName("Should open lockers without error")
    void testOpenLockers() {
        List<Locker> lockers = Arrays.asList(
            new Locker("apache-test", 0, 200, 300, 400, Accessibility.NONE, "pkg-001"),
            new Locker("apache-test", 1, 200, 300, 400, Accessibility.NONE, "pkg-002")
        );

        assertDoesNotThrow(() -> lockerService.openLockers(lockers));
    }

    @Test
    @DisplayName("Should handle empty locker list for opening")
    void testOpenLockers_Empty() {
        List<Locker> lockers = Arrays.asList();

        assertDoesNotThrow(() -> lockerService.openLockers(lockers));
    }

    @Test
    @DisplayName("Should handle partial height/width violation with depth ok")
    void testReserveLockers_HeightExceeds() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-009",
            new String[]{"pkg-tall"},
            new int[]{150},
            new int[]{350},  // Exceeds max height of 300
            new int[]{350}
        );

        assertThrows(ConflictException.class, () ->
            lockerService.reserveLockers(request, availableLockers)
        );
    }

    @Test
    @DisplayName("Should reserve multiple packages with different sizes")
    void testReserveLockers_DifferentSizes() {
        CreateLockersReservation request = new CreateLockersReservation(
            2,
            "order-010",
            new String[]{"pkg-small", "pkg-medium"},
            new int[]{50, 150},
            new int[]{50, 250},
            new int[]{50, 350}
        );

        Locker[] reserved = lockerService.reserveLockers(request, availableLockers);

        assertEquals(2, reserved.length);
        assertNotEquals(reserved[0].index(), reserved[1].index());
    }

    @Test
    @DisplayName("Should update multiple package IDs using batch operation")
    void testUpdatePackageIds_BatchOperation() {
        // Given
        String apacheId = "apache-batch-update";
        int[] lockerIndices = {0, 1, 2, 3, 4};
        String[] packageIds = {"pkg-batch-1", "pkg-batch-2", "pkg-batch-3", "pkg-batch-4", "pkg-batch-5"};

        // When & Then - should not throw exception
        assertDoesNotThrow(() ->
            lockerService.updatePackageIds(apacheId, lockerIndices, packageIds)
        );
    }

    @Test
    @DisplayName("Should handle large batch update of locker package IDs")
    void testUpdatePackageIds_LargeBatch() {
        // Given
        String apacheId = "apache-large-batch";
        int[] lockerIndices = new int[50];
        String[] packageIds = new String[50];
        
        for (int i = 0; i < 50; i++) {
            lockerIndices[i] = i;
            packageIds[i] = "pkg-large-" + i;
        }

        // When & Then - should complete without error
        assertDoesNotThrow(() ->
            lockerService.updatePackageIds(apacheId, lockerIndices, packageIds)
        );
    }

    @Test
    @DisplayName("Should handle empty arrays in batch update")
    void testUpdatePackageIds_EmptyArrays() {
        // Given
        String apacheId = "apache-empty-batch";
        int[] lockerIndices = {};
        String[] packageIds = {};

        // When & Then - should not throw exception
        assertDoesNotThrow(() ->
            lockerService.updatePackageIds(apacheId, lockerIndices, packageIds)
        );
    }

    @Test
    @DisplayName("Should update package IDs for consecutive lockers")
    void testUpdatePackageIds_ConsecutiveLockers() {
        // Given
        String apacheId = "apache-consecutive";
        int[] lockerIndices = {10, 11, 12};
        String[] packageIds = {"pkg-10", "pkg-11", "pkg-12"};

        // When & Then
        assertDoesNotThrow(() ->
            lockerService.updatePackageIds(apacheId, lockerIndices, packageIds)
        );
    }
}
