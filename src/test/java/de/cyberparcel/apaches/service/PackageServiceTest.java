package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.entity.Package;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.OrderRepository;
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

    @Autowired
    private OrderRepository orderRepository;

    @Test
    @DisplayName("Should add single package successfully")
    void testAddPackage() {
        // Given
        orderRepository.save(new Order("order-1", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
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
        orderRepository.save(new Order("order-batch", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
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
        orderRepository.save(new Order("order-large", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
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
    @DisplayName("Should throw NullPointerException when package is null in addPackage")
    void testAddPackage_NullPackage() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            packageService.addPackage(null);
        });
    }

    @Test
    @DisplayName("Should throw NullPointerException when package list is null in addPackages")
    void testAddPackages_NullList() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            packageService.addPackages(null);
        });
    }

    @Test
    @DisplayName("Should handle null order ID gracefully in deletePackagesForOrder")
    void testDeletePackagesForOrder_NullOrderId() {
        // Given
        orderRepository.save(new Order("order-test", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
        Package pkg = new Package("pkg-test", "order-test");
        packageService.addPackage(pkg);

        // When - calling with null should not throw exception but also not delete anything
        assertDoesNotThrow(() -> {
            packageService.deletePackagesForOrder(null);
        });

        // Then - package should still exist
        assertTrue(packageRepository.existsById("pkg-test"));
    }

    @Test
    @DisplayName("Should handle package with null ID")
    void testAddPackage_NullPackageId() {
        // Given
        orderRepository.save(new Order("order-null-pkg", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
        Package pkg = new Package(null, "order-null-pkg");

        // When & Then - should throw exception due to database constraint
        assertThrows(Exception.class, () -> {
            packageService.addPackage(pkg);
        });
    }

    @Test
    @DisplayName("Should handle package with null order ID")
    void testAddPackage_NullOrderId() {
        // Given
        Package pkg = new Package("pkg-null-order", null);

        // When & Then - should throw exception due to database constraint
        assertThrows(Exception.class, () -> {
            packageService.addPackage(pkg);
        });
    }

    @Test
    @DisplayName("Should delete packages for order")
    void testDeletePackagesForOrder() {
        // Given
        orderRepository.save(new Order("order-delete", OrderType.INCOMING, OrderStatus.GOING_TO_APACHE, null, "123456"));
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
