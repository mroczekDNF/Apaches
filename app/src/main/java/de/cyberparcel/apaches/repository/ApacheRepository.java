package de.cyberparcel.apaches.repository;

import de.cyberparcel.apaches.model.Apache;
import de.cyberparcel.apaches.model.WorkingHours;
import de.cyberparcel.apaches.model.Locker;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ApacheRepository {
    
    private final JdbcTemplate jdbcTemplate;
    
    public ApacheRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    
    /**
     * Save a new Apache parcel locker in the system
     * @param apache Apache entity including location, accessibility, and working hours
     * @return the ID of the saved Apache
     */
    @Transactional
    public String save(Apache apache) {
        // Insert Apache
        String insertApacheSql = """
            INSERT INTO apaches (id, location, is_accessible, is_round_the_clock)
            VALUES (?, ?, ?, ?)
            """;
        
        jdbcTemplate.update(
            insertApacheSql,
            apache.id(),
            apache.location(),
            apache.isAccessible(),
            apache.isRoundTheClock()
        );
        
        // Insert working hours if not 24/7
        if (!apache.isRoundTheClock() && apache.workingHours() != null) {
            String insertWorkingDaysSql = """
                INSERT INTO working_days (apache_id, weekday, opening_time, closing_time)
                VALUES (?, ?::weekday, ?::timetz, ?::timetz)
                """;
            
            for (WorkingHours workingHours : apache.workingHours()) {
                jdbcTemplate.update(
                    insertWorkingDaysSql,
                    apache.id(),
                    workingHours.weekday().name(),
                    workingHours.openingTime(),
                    workingHours.closingTime()
                );
            }
        }
        
        // Insert lockers
        if (apache.lockers() != null && !apache.lockers().isEmpty()) {
            String insertLockersSql = """
                INSERT INTO lockers (apache_id, index, width, height, depth, is_accessible, package_id)
                VALUES (?, ?, ?, ?, ?, ?, NULL)
                """;
            
            for (Locker locker : apache.lockers()) {
                jdbcTemplate.update(
                    insertLockersSql,
                    apache.id(),
                    locker.index(),
                    locker.widthMm(),
                    locker.heightMm(),
                    locker.depthMm(),
                    locker.isAccessible()
                );
            }
        }
        
        return apache.id();
    }
    
    /**
     * Check if Apache with given ID already exists
     * @param apacheId Apache ID to check
     * @return true if exists, false otherwise
     */
    public boolean existsById(String apacheId) {
        String sql = "SELECT COUNT(*) FROM apaches WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, apacheId);
        return count != null && count > 0;
    }

    /**
     * Retrieve a list of all registered Apaches
     * @return List of Apache entities
     */
    //AS: czy na pewno Dto jest tym, co repozytorium powinno zwracać? Czy nei powinien to być model?
    //UPDATE: Now returning Apache entities instead of DTOs
    public List<Apache> findAll() {
        String sql = "SELECT * FROM apaches";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            // Map ResultSet to Apache entity
            String id = rs.getString("id");
            String location = rs.getString("location");
            boolean isAccessible = rs.getBoolean("is_accessible");
            boolean isRoundTheClock = rs.getBoolean("is_round_the_clock");
            
            // TODO: Fetch working hours and lockers for this Apache
            // List<WorkingHours> workingHours = fetchWorkingHoursForApache(id);
            // List<Locker> lockers = fetchLockersForApache(id);
            List<WorkingHours> workingHours = null;
            List<Locker> lockers = null;
            
            return new Apache(id, location, isAccessible, isRoundTheClock, workingHours, lockers);
        });
    }

}