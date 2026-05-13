package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.repository.PackageRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("PackageService Tests")
@Transactional
class PackageServiceTest {

    @Autowired
    private PackageService packageService;

    @Autowired
    private PackageRepository packageRepository;
}
