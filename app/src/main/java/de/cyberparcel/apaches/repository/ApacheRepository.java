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

    public ApacheRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Save a new Apache parcel locker in the system
     * 
     * @param apache Apache entity including location, accessibility, and working
     *               hours
     * @return the ID of the saved Apache
     */
    @Transactional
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
        if (apache.workingHoursModel() == WorkingHoursModel.WORKING_DAYS && apache.workingHours() != null) {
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
            String insertLockersSql = """
                    INSERT INTO lockers (apache_id, indx, width_mm, height_mm, depth_mm, accessibility, package_id)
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
                        locker.accessibility().name());
            }
        }

        return apache.id();
    }

    /**
     * Delete Apache with the given ID
     * 
     * @param apacheId Apache ID to delete
     */
    public void deleteById(String apacheId) {
        jdbcTemplate.update("DELETE FROM lockers WHERE apache_id = ?", apacheId);
        jdbcTemplate.update("DELETE FROM working_days WHERE apache_id = ?", apacheId);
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