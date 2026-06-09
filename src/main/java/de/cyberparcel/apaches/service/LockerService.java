package de.cyberparcel.apaches.service;

import java.util.List;
import java.util.concurrent.locks.Lock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.repository.LockerRepository;

@Service
public class LockerService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(LockerService.class);
    private final LockerRepository lockerRepository;

    public LockerService(LockerRepository lockerRepository) {
        this.lockerRepository = lockerRepository;
    }

    /**
     * Reserves lockers for the given order. The lockers are reserved in the order
     * of the available lockers list, so it is recommended to sort the available
     * lockers by size before calling this method.
     * 
     * @param clr              Reservation request containing packages with their
     *                         dimensions and order id.
     * @param availableLockers List of lockers that are available for reservation.
     *                         It is recommended to sort the lockers by size before
     *                         calling this method.
     * @throws ConflictException If there are not enough lockers to fit the
     *                           packages.
     * @return Reserved lockers.
     */
    public Locker[] reserveLockers(CreateLockersReservation clr, List<Locker> availableLockers) {
        logger.info("Reserving lockers for order {} with {} packages from {} possibly available lockers", clr.orderId(),
                clr.count(), availableLockers.size());
        Locker[] lockers = new Locker[clr.count()];

        for (int i = 0; i < clr.count(); i++) {
            boolean foundLocker = false;
            for (Locker locker : availableLockers) {
                logger.debug("Checking locker {} for package {} with dimensions {}x{}x{}", locker, clr.packageId()[i],
                        clr.widthMm()[i], clr.heightMm()[i], clr.depthMm()[i]);
                if (locker.packageId() != null || clr.widthMm()[i] > locker.widthMm()
                        || clr.heightMm()[i] > locker.heightMm()
                        || clr.depthMm()[i] > locker.depthMm()) {
                    continue;
                }

                logger.debug("Locker {} fits package {}", locker, clr.packageId()[i]);

                boolean notTaken = true;
                for (int ii = 0; ii < i; ii++) {
                    if (lockers[ii].index() == locker.index()) {
                        notTaken = false;
                        break;
                    }
                }

                if (!notTaken) {
                    continue;
                }

                lockers[i] = locker;
                foundLocker = true;
                logger.debug("Assigned locker {} to package {}", locker, clr.packageId()[i]);
                break;
            }

            if (!foundLocker) {
                throw new ConflictException("Failed to find a locker for package " + clr.packageId()[i]);
            }
        }
        return lockers;
    }

    public void updatePackageId(String apacheId, int lockerIndex, String packageId) {
        logger.info("Updating locker with Apache ID: {} and index: {} to set package ID: {}", apacheId, lockerIndex, packageId);
        lockerRepository.updatePackageId(apacheId, lockerIndex, packageId);
    }

    public void updatePackageIds(String apacheId, int[] lockerIndices, String[] packageIds) {
        logger.info("Batch updating {} lockers with Apache ID: {}", lockerIndices.length, apacheId);
        lockerRepository.updatePackageIds(apacheId, lockerIndices, packageIds);
    }

    public List<Locker> getLockersForOrder(String apacheId, String orderId) {
        logger.info("Getting lockers for order {} in apache {}", orderId, apacheId);
        return lockerRepository.getLockersForOrder(apacheId, orderId);
    }

    public void openLockers(List<Locker> lockers) {
        logger.info("Opening lockers: {}", lockers);
        // TODO: send a request to the apache controller to open the lockers. or smth else idrk.
    }
}
