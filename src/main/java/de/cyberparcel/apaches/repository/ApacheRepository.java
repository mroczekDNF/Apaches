package de.cyberparcel.apaches.repository;

import java.sql.ResultSet;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.WorkingHours;
import de.cyberparcel.apaches.entity.WorkingHoursModel;

@Repository
public class ApacheRepository {

    private final JdbcTemplate jdbcTemplate;
    private final LockerRepository lockerRepository;

    public ApacheRepository(JdbcTemplate jdbcTemplate, LockerRepository lockerRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.lockerRepository = lockerRepository;
    }

    /**
     * Save a new Apache parcel locker in the system
     * 
     * @param apache Apache entity including location, accessibility, and working
     *               hours
     * @return the ID of the saved Apache
     */
    public String save(Apache apache) {
        // Insert Apache
        String insertApacheSql = """
                INSERT INTO apaches (id, location, accessibility, working_hours_model)
                VALUES (?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                insertApacheSql,
                apache.id(),
                apache.location(),
                apache.accessibility().name(),
                apache.workingHoursModel().name());

        // Insert working hours if not 24/7
        if (apache.workingHoursModel() == WorkingHoursModel.HOURS && apache.workingHours() != null) {
            String insertWorkingDaysSql = """
                    INSERT INTO working_days (apache_id, weekday, opening_time, closing_time)
                    VALUES (?, ?, ?, ?)
                    """;

            for (WorkingHours workingHours : apache.workingHours()) {
                jdbcTemplate.update(
                        insertWorkingDaysSql,
                        apache.id(),
                        workingHours.weekday().name(),
                        workingHours.openingTime(),
                        workingHours.closingTime());
            }
        }

        // Insert lockers
        if (apache.lockers() != null && !apache.lockers().isEmpty()) {
            lockerRepository.save(apache.lockers());
        }

        return apache.id();
    }

    /**
     * Delete Apache with the given ID along with all related data
     *
     * @param apacheId Apache ID to delete
     */
    @Transactional
public void deleteById(String apacheId) {
    List<String> packagesInLockers = jdbcTemplate.queryForList("""
        SELECT DISTINCT package_id
        FROM lockers
        WHERE apache_id = ? AND package_id IS NOT NULL
        """, String.class, apacheId);

    if (packagesInLockers.isEmpty()) {
        // Jeśli nie ma pakietów, usuwamy szafki i resztę danych przypisanych do Apache
        jdbcTemplate.update("DELETE FROM lockers WHERE apache_id = ?", apacheId);
        deleteApacheCoreAndDirectRelations(apacheId);
        return;
    }

    String placeholdersForLockers = String.join(",", java.util.Collections.nCopies(packagesInLockers.size(), "?"));
    List<String> orderIds = jdbcTemplate.queryForList("""
        SELECT DISTINCT order_id
        FROM packages
        WHERE id IN (""" + placeholdersForLockers + ")",
        String.class,
        packagesInLockers.toArray());

    String placeholdersForOrders = String.join(",", java.util.Collections.nCopies(orderIds.size(), "?"));
    List<String> allRelatedPackageIds = jdbcTemplate.queryForList("""
        SELECT id
        FROM packages
        WHERE order_id IN (""" + placeholdersForOrders + ")",
        String.class,
        orderIds.toArray());

    String placeholdersForAllPackages = String.join(",", java.util.Collections.nCopies(allRelatedPackageIds.size(), "?"));
    
    // 1. Odpinamy pakiety
    jdbcTemplate.update("""
        UPDATE lockers 
        SET package_id = NULL 
        WHERE package_id IN (""" + placeholdersForAllPackages + ")", 
        allRelatedPackageIds.toArray());

    // 2. Usuwamy szafki
    jdbcTemplate.update("DELETE FROM lockers WHERE apache_id = ?", apacheId);

    // 3. Usuwamy pakiety
    jdbcTemplate.update("""
        DELETE FROM packages 
        WHERE id IN (""" + placeholdersForAllPackages + ")", 
        allRelatedPackageIds.toArray());

    // 4. Usuwamy zamówienia
    jdbcTemplate.update("""
        DELETE FROM orders 
        WHERE id IN (""" + placeholdersForOrders + ")", 
        orderIds.toArray());

    // 5. Usuwamy czysty rekord Apache i jego bezpośrednie relacje
    deleteApacheCoreAndDirectRelations(apacheId);
}

private void deleteApacheCoreAndDirectRelations(String apacheId) {
    jdbcTemplate.update("DELETE FROM working_days WHERE apache_id = ?", apacheId);
    jdbcTemplate.update("DELETE FROM apache_issues WHERE apache_id = ?", apacheId);
    jdbcTemplate.update("DELETE FROM apaches WHERE id = ?", apacheId);
}

    /**
     * Check if Apache with given ID already exists
     * 
     * @param apacheId Apache ID to check
     * @return true if exists, false otherwise
     */
    public boolean existsById(String apacheId) {
        String sql = "SELECT COUNT(*) FROM apaches WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, apacheId);
        return count != null && count > 0;
    }

    @NonNull
    private final RowMapper<WorkingHours> workingHoursMapper = (rs, rowNum) -> {
        return new WorkingHours(
                rs.getString("apache_id"),
                java.time.DayOfWeek.valueOf(rs.getString("weekday")),
                rs.getObject("opening_time", java.time.LocalTime.class),
                rs.getObject("closing_time", java.time.LocalTime.class));
    };

    @NonNull
    private final RowMapper<Locker> lockersMapper = (rs, rowNum) -> {
        return new Locker(
                rs.getString("apache_id"),
                rs.getInt("indx"),
                rs.getInt("width_mm"),
                rs.getInt("height_mm"),
                rs.getInt("depth_mm"),
                Accessibility.valueOf(rs.getString("accessibility")),
                rs.getString("package_id"));
    };

    @NonNull
    private final RowMapper<Apache> apacheRowMapper = (rs, rowNum) -> {
        // Map ResultSet to Apache entity
        String id = rs.getString("id");
        String location = rs.getString("location");
        Accessibility accessibility = Accessibility.valueOf(rs.getString("accessibility"));
        WorkingHoursModel workingHoursModel = WorkingHoursModel.valueOf(rs.getString("working_hours_model"));

        List<WorkingHours> workingHours = fetchWorkingHoursForApache(id);
        List<Locker> lockers = fetchLockersForApache(id);

        return new Apache(id, location, accessibility, workingHoursModel, workingHours, lockers);
    };

    /**
     * Retrieve a list of all registered Apaches
     * 
     * @return List of Apache entities
     */
    // AS: czy na pewno Dto jest tym, co repozytorium powinno zwracać? Czy nei
    // powinien to być model?
    // UPDATE: Now returning Apache entities instead of DTOs
    public List<Apache> findAll() {
        String sql = "SELECT * FROM apaches";
        return jdbcTemplate.query(sql, apacheRowMapper);
    }

    /**
     * Retreive an Apache by its ID
     * 
     * @return The Apache
     */
    public Apache findById(String apacheId) {
        String sql = "SELECT * FROM apaches WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, apacheRowMapper, apacheId);
    }

    // TODO: these should be moved to their own repos
    //

    private List<WorkingHours> fetchWorkingHoursForApache(String apacheId) {
        String sql = "SELECT * FROM working_days WHERE apache_id = ?";
        return jdbcTemplate.query(sql, workingHoursMapper, apacheId);
    }

    private List<Locker> fetchLockersForApache(String apacheId) {
        String sql = "SELECT * FROM lockers WHERE apache_id = ?";
        return jdbcTemplate.query(sql, lockersMapper, apacheId);
    }

}