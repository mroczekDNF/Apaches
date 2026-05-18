package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Package;
import de.cyberparcel.apaches.repository.PackageRepository;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("PackageService Tests")
@ActiveProfiles("test")
@Transactional
class PackageServiceTest {

    @Autowired
    private PackageService packageService;

    @Autowired
    private PackageRepository packageRepository;

    @Test
    @DisplayName("Should add single package successfully")
    void testAddPackage() {
        // Given
        Package pkg = new Package("pkg-single", "order-1");

        // When
        packageService.addPackage(pkg);

        // Then
        assertTrue(packageRepository.existsById("pkg-single"));
    }

    @Test
    @DisplayName("Should add multiple packages using batch operation")
    void testAddPackages_BatchOperation() {
        // Given
        List<Package> packages = Arrays.asList(
            new Package("pkg-batch-1", "order-batch"),
            new Package("pkg-batch-2", "order-batch"),
            new Package("pkg-batch-3", "order-batch"),
            new Package("pkg-batch-4", "order-batch"),
            new Package("pkg-batch-5", "order-batch")
        );

        // When
        packageService.addPackages(packages);

        // Then
        assertTrue(packageRepository.existsById("pkg-batch-1"));
        assertTrue(packageRepository.existsById("pkg-batch-2"));
        assertTrue(packageRepository.existsById("pkg-batch-3"));
        assertTrue(packageRepository.existsById("pkg-batch-4"));
        assertTrue(packageRepository.existsById("pkg-batch-5"));
    }

    @Test
    @DisplayName("Should handle empty list in batch operation")
    void testAddPackages_EmptyList() {
        // Given
        List<Package> packages = Arrays.asList();

        // When & Then - should not throw exception
        assertDoesNotThrow(() -> packageService.addPackages(packages));
    }

    @Test
    @DisplayName("Should add large batch of packages efficiently")
    void testAddPackages_LargeBatch() {
        // Given - 50 packages
        List<Package> packages = new java.util.ArrayList<>();
        for (int i = 1; i <= 50; i++) {
            packages.add(new Package("pkg-large-" + i, "order-large"));
        }

        // When
        packageService.addPackages(packages);

        // Then - verify all were added
        for (int i = 1; i <= 50; i++) {
            assertTrue(packageRepository.existsById("pkg-large-" + i));
        }
    }

    @Test
    @DisplayName("Should delete packages for order")
    void testDeletePackagesForOrder() {
        // Given
        List<Package> packages = Arrays.asList(
            new Package("pkg-delete-1", "order-delete"),
            new Package("pkg-delete-2", "order-delete")
        );
        packageService.addPackages(packages);

        // When
        packageService.deletePackagesForOrder("order-delete");

        // Then
        assertFalse(packageRepository.existsById("pkg-delete-1"));
        assertFalse(packageRepository.existsById("pkg-delete-2"));
    }
}
