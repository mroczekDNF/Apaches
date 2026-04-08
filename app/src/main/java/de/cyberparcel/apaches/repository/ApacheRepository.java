package de.cyberparcel.apaches.repository;

import de.cyberparcel.apaches.dto.ApacheDto;
import de.cyberparcel.apaches.dto.WorkingHoursDto;
import de.cyberparcel.apaches.dto.LockerDto;
import de.cyberparcel.apaches.model.Weekdays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
            apacheDto.getId(),
            apacheDto.getLocation(),
            apacheDto.isAccessible(),
            apacheDto.isRoundTheClock()
        );
        
        // Insert working hours if not 24/7
        if (!apacheDto.isRoundTheClock() && apacheDto.getWorkingHours() != null) {
            String insertWorkingDaysSql = """
                INSERT INTO working_days (apache_id, weekday, opening_time, closing_time)
                VALUES (?, ?::weekday, ?, ?)
                """;
            
            for (WorkingHoursDto workingHours : apacheDto.getWorkingHours()) {
                jdbcTemplate.update(
                    insertWorkingDaysSql,
                    apacheDto.getId(),
                    workingHours.getWeekday().name(),
                    workingHours.getOpeningTime(),
                    workingHours.getClosingTime()
                );
            }
        }
        
        // Insert lockers
        if (apacheDto.getLockers() != null && !apacheDto.getLockers().isEmpty()) {
            String insertLockersSql = """
                INSERT INTO lockers (apache_id, index, width, height, depth, is_accessible, package_id)
                VALUES (?, ?, ?, ?, ?, ?, NULL)
                """;
            
            for (LockerDto locker : apacheDto.getLockers()) {
                jdbcTemplate.update(
                    insertLockersSql,
                    apacheDto.getId(),
                    locker.getIndex(),
                    locker.getWidth(),
                    locker.getHeight(),
                    locker.getDepth(),
                    locker.isAccessible()
                );
            }
        }
        
        return apacheDto.getId();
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
}