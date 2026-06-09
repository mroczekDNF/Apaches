package de.cyberparcel.apaches.model;

public record Statistics(
    /** Total number of orders in the system */
    long totalOrders,
    
    /** Number of orders with status PICKED_UP or RETURNED */
    long completedOrders,
    
    /** Percentage of completed orders (completedOrders / totalOrders * 100) */
    double completionRate,
    
    /** Number of lockers without any package assigned */
    long availableLockers,
    
    /** Total number of lockers across all apaches */
    long totalLockers,
    
    /** Percentage of available lockers (availableLockers / totalLockers * 100) */
    double lockerAvailability,
    
    /** Total number of packages in the system */
    long totalPackages,
    
    /** Number of packages linked to orders not yet completed (not PICKED_UP or RETURNED) */
    long pendingPackages,
    
    /** Number of packages linked to orders with status RETURNED */
    long returnedPackages
) {
}
