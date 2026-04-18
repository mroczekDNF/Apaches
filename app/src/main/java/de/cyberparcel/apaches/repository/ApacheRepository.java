package de.cyberparcel.apaches.repository;

import de.cyberparcel.apaches.dto.ApacheDto;
import de.cyberparcel.apaches.dto.WorkingHoursDto;
import de.cyberparcel.apaches.dto.LockerDto;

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
     * Register a new Apache parcel locker in the system
     * @param apacheDto Apache data including location, accessibility, and working hours
     * @return the ID of the registered Apache
     */
    @Transactional
    public String registerApache(ApacheDto apacheDto) {
        // Insert Apache
        String insertApacheSql = """
            INSERT INTO apaches (id, location, is_accessible, is_round_the_clock)
            VALUES (?, ?, ?, ?)
            """;
        
        jdbcTemplate.update(
            insertApacheSql,
            apacheDto.id(),
            apacheDto.location(),
            apacheDto.isAccessible(),
            apacheDto.isRoundTheClock()
        );
        
        // Insert working hours if not 24/7
        if (!apacheDto.isRoundTheClock() && apacheDto.workingHours() != null) {
            String insertWorkingDaysSql = """
                INSERT INTO working_days (apache_id, weekday, opening_time, closing_time)
                VALUES (?, ?::weekday, ?, ?)
                """;
            
            for (WorkingHoursDto workingHours : apacheDto.workingHours()) {
                jdbcTemplate.update(
                    insertWorkingDaysSql,
                    apacheDto.id(),
                    workingHours.weekday(),
                    workingHours.openingTime(),
                    workingHours.closingTime()
                );
            }
        }
        
        // Insert lockers
        if (apacheDto.lockers() != null && !apacheDto.lockers().isEmpty()) {
            String insertLockersSql = """
                INSERT INTO lockers (apache_id, index, width, height, depth, is_accessible, package_id)
                VALUES (?, ?, ?, ?, ?, ?, NULL)
                """;
            
            for (LockerDto locker : apacheDto.lockers()) {
                jdbcTemplate.update(
                    insertLockersSql,
                    apacheDto.id(),
                    locker.index(),
                    locker.dimensions().width(),
                    locker.dimensions().height(),
                    locker.dimensions().depth(),
                    locker.isAccessible()
                );
            }
        }
        
        return apacheDto.id();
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
     * @return List of ApacheDto representing all Apaches
     */
    //AS: czy na pewno Dto jest tym, co repozytorium powinno zwracać? Czy nei powinien to być model?
    public List<ApacheDto> listAllApaches() {
        String sql = "SELECT * FROM apaches";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            // Map ResultSet to ApacheDto
            String id = rs.getString("id");
            String location = rs.getString("location");
            boolean isAccessible = rs.getBoolean("is_accessible");
            boolean isRoundTheClock = rs.getBoolean("is_round_the_clock");
            
            // TODO: Fetch working hours and lockers for this Apache
            // List<WorkingHoursDto> workingHours = fetchWorkingHoursForApache(id);
            // List<LockerDto> lockers = fetchLockersForApache(id);
            List<WorkingHoursDto> workingHours = null;
            List<LockerDto> lockers = null;
            
            return new ApacheDto(id, location, isAccessible, isRoundTheClock, workingHours, lockers);
        });
    }

}