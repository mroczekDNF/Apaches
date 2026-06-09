package de.cyberparcel.apaches.service;

import java.util.List;

import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.repository.PackageRepository;
import de.cyberparcel.apaches.entity.Package;

@Service
public class PackageService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(LockerService.class);
    private final PackageRepository packageRepository;

    public PackageService(PackageRepository packageRepository) {
        this.packageRepository = packageRepository;
    }

    public void addPackage(Package p) {
        logger.info("Adding package with ID: {} and order ID: {} to the database", p.id(), p.orderId());
        packageRepository.save(p);
    }

    public void addPackages(List<Package> packages) {
        logger.info("Adding {} packages to the database", packages.size());
        packageRepository.saveAll(packages);
    }

    public void deletePackagesForOrder(String orderId) {
        logger.info("Deleting packages for order with ID: {}", orderId);
        packageRepository.deleteByOrderId(orderId);
    }
}
