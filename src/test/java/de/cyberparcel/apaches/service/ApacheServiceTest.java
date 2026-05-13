package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.WorkingHoursModel;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.repository.ApacheRepository;
import de.cyberparcel.apaches.repository.LockerRepository;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("ApacheService Tests")
@Transactional
class ApacheServiceTest {

    @Autowired
    private ApacheService apacheService;

    @Autowired
    private ApacheRepository apacheRepository;

    @Autowired
    private LockerRepository lockerRepository;

    @Test
    @DisplayName("Should register Apache successfully")
    void testRegisterApache_Success() {
        Apache apache = new Apache(
            "ap0001",
            "Location 1",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        String registeredId = apacheService.registerApache(apache);

        assertNotNull(registeredId);
        assertEquals("ap0001", registeredId);
        assertTrue(apacheRepository.existsById("ap0001"));
    }

    @Test
    @DisplayName("Should throw ConflictException when registering duplicate Apache")
    void testRegisterApache_DuplicateId() {
        Apache apache1 = new Apache(
            "ap0002",
            "Location 1",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        apacheService.registerApache(apache1);

        Apache apache2 = new Apache(
            "ap0002",
            "Location 2",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        assertThrows(ConflictException.class, () ->
            apacheService.registerApache(apache2)
        );
    }

    @Test
    @DisplayName("Should unregister Apache successfully")
    void testUnregisterApache_Success() {
        Apache apache = new Apache(
            "ap0003",
            "Location 1",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        apacheService.registerApache(apache);
        assertTrue(apacheRepository.existsById("ap0003"));

        apacheService.unregisterApache("ap0003");

        assertFalse(apacheRepository.existsById("ap0003"));
    }

    @Test
    @DisplayName("Should throw NotFoundException when unregistering non-existent Apache")
    void testUnregisterApache_NotFound() {
        assertThrows(NotFoundException.class, () ->
            apacheService.unregisterApache("non-existent")
        );
    }

    @Test
    @DisplayName("Should find Apache by ID")
    void testFindById_Success() {
        Apache apache = new Apache(
            "ap0004",
            "Location 1",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        apacheService.registerApache(apache);

        Apache found = apacheService.findById("ap0004");

        assertNotNull(found);
        assertEquals("ap0004", found.id());
        assertEquals("Location 1", found.location());
    }

    @Test
    @DisplayName("Should throw NotFoundException when finding non-existent Apache")
    void testFindById_NotFound() {
        assertThrows(NotFoundException.class, () ->
            apacheService.findById("non-existent")
        );
    }

    @Test
    @DisplayName("Should list all registered Apaches")
    void testListAllApaches() {
        Apache apache1 = new Apache(
            "ap0005",
            "Location 1",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );
        Apache apache2 = new Apache(
            "ap0006",
            "Location 2",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            null
        );

        apacheService.registerApache(apache1);
        apacheService.registerApache(apache2);

        var apaches = apacheService.listAllApaches();

        assertNotNull(apaches);
        assertTrue(apaches.size() >= 2);
    }

    @Test
    @DisplayName("Should register Apache with lockers and verify they are persisted")
    void testRegisterApache_WithLockers() {
        List<Locker> lockers = Arrays.asList(
            new Locker("ap0007", 0, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0007", 1, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0007", 2, 150, 250, 350, Accessibility.TOP, null),
            new Locker("ap0007", 3, 100, 100, 100, Accessibility.BOTTOM, null)
        );

        Apache apache = new Apache(
            "ap0007",
            "Location with Lockers",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            lockers
        );

        String registeredId = apacheService.registerApache(apache);

        assertEquals("ap0007", registeredId);
        assertTrue(apacheRepository.existsById("ap0007"));

        // Verify Apache was saved
        Apache retrievedApache = apacheRepository.findById("ap0007");
        assertNotNull(retrievedApache);
        assertEquals("Location with Lockers", retrievedApache.location());
        assertEquals(4, retrievedApache.lockers().size());

        // Verify all lockers were saved with correct properties
        List<Locker> retrievedLockers = retrievedApache.lockers();
        
        // Check locker 0
        Locker locker0 = retrievedLockers.get(0);
        assertEquals(0, locker0.index());
        assertEquals(200, locker0.widthMm());
        assertEquals(300, locker0.heightMm());
        assertEquals(400, locker0.depthMm());
        assertEquals(Accessibility.NONE, locker0.accessibility());
        
        // Check locker 2 with TOP accessibility
        Locker locker2 = retrievedLockers.get(2);
        assertEquals(2, locker2.index());
        assertEquals(150, locker2.widthMm());
        assertEquals(250, locker2.heightMm());
        assertEquals(350, locker2.depthMm());
        assertEquals(Accessibility.TOP, locker2.accessibility());
        
        // Check locker 3 with BOTTOM accessibility
        Locker locker3 = retrievedLockers.get(3);
        assertEquals(3, locker3.index());
        assertEquals(100, locker3.widthMm());
        assertEquals(100, locker3.heightMm());
        assertEquals(100, locker3.depthMm());
        assertEquals(Accessibility.BOTTOM, locker3.accessibility());
    }

    @Test
    @DisplayName("Should register Apache with different locker sizes")
    void testRegisterApache_VariousLockerSizes() {
        List<Locker> lockers = Arrays.asList(
            new Locker("ap0008", 0, 500, 600, 700, Accessibility.NONE, null),  // Large
            new Locker("ap0008", 1, 300, 300, 300, Accessibility.NONE, null),  // Medium
            new Locker("ap0008", 2, 100, 100, 100, Accessibility.NONE, null)   // Small
        );

        Apache apache = new Apache(
            "ap0008",
            "Multi-Size Lockers",
            Accessibility.NONE,
            WorkingHoursModel.HOURS,
            null,
            lockers
        );

        apacheService.registerApache(apache);
        Apache retrieved = apacheRepository.findById("ap0008");

        assertNotNull(retrieved);
        assertEquals(3, retrieved.lockers().size());
        
        // Verify sizes are preserved
        assertEquals(500, retrieved.lockers().get(0).widthMm());
        assertEquals(300, retrieved.lockers().get(1).widthMm());
        assertEquals(100, retrieved.lockers().get(2).widthMm());
    }

    @Test
    @DisplayName("Should preserve all locker data when registering Apache")
    void testRegisterApache_AllLockerDataPreserved() {
        List<Locker> lockers = Arrays.asList(
            new Locker("ap0009", 0, 200, 300, 400, Accessibility.BOTTOM, null),
            new Locker("ap0009", 1, 250, 350, 450, Accessibility.TOP, null)
        );

        Apache apache = new Apache(
            "ap0009",
            "Test Location",
            Accessibility.BOTTOM,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            lockers
        );

        apacheService.registerApache(apache);
        Apache retrieved = apacheRepository.findById("ap0009");
        List<Locker> retrievedLockers = retrieved.lockers();

        // Verify first locker
        Locker locker0 = retrievedLockers.get(0);
        assertEquals("ap0009", locker0.apacheId());
        assertEquals(0, locker0.index());
        assertEquals(200, locker0.widthMm());
        assertEquals(300, locker0.heightMm());
        assertEquals(400, locker0.depthMm());
        assertEquals(Accessibility.BOTTOM, locker0.accessibility());
        assertNull(locker0.packageId());

        // Verify second locker
        Locker locker1 = retrievedLockers.get(1);
        assertEquals("ap0009", locker1.apacheId());
        assertEquals(1, locker1.index());
        assertEquals(250, locker1.widthMm());
        assertEquals(350, locker1.heightMm());
        assertEquals(450, locker1.depthMm());
        assertEquals(Accessibility.TOP, locker1.accessibility());
        assertNull(locker1.packageId());
    }

    @Test
    @DisplayName("Should handle Apache with single locker")
    void testRegisterApache_SingleLocker() {
        List<Locker> lockers = Arrays.asList(
            new Locker("ap0010", 0, 400, 500, 600, Accessibility.NONE, null)
        );

        Apache apache = new Apache(
            "ap0010",
            "Single Locker Apache",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            lockers
        );

        apacheService.registerApache(apache);
        Apache retrieved = apacheRepository.findById("ap0010");

        assertNotNull(retrieved);
        assertEquals(1, retrieved.lockers().size());
        assertEquals(0, retrieved.lockers().get(0).index());
    }

    @Test
    @DisplayName("Should handle Apache with many lockers")
    void testRegisterApache_ManyLockers() {
        List<Locker> lockers = Arrays.asList(
            new Locker("ap0011", 0, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 1, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 2, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 3, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 4, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 5, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 6, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 7, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 8, 200, 300, 400, Accessibility.NONE, null),
            new Locker("ap0011", 9, 200, 300, 400, Accessibility.NONE, null)
        );

        Apache apache = new Apache(
            "ap0011",
            "Many Lockers",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            lockers
        );

        apacheService.registerApache(apache);
        Apache retrieved = apacheRepository.findById("ap0011");

        assertNotNull(retrieved);
        assertEquals(10, retrieved.lockers().size());
        
        // Verify all indices are present
        for (int i = 0; i < 10; i++) {
            assertEquals(i, retrieved.lockers().get(i).index());
        }
    }
}
