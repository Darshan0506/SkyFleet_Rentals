package com.skyfleet.rentals.repository;
import com.skyfleet.rentals.entity.Booking;
import com.skyfleet.rentals.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    
    @Query("select b from Booking b where b.user.id= :id")
    List<Booking> getBookingsByCustomerId(Long id);
    
    //MAIN METHOD: Check for overlapping bookings for a specific drone
    @Query("SELECT b FROM Booking b WHERE b.drone.id = :droneId AND " +
           "b.status NOT IN ('CANCELLED') AND " +
           "b.endTime > CURRENT_TIMESTAMP AND " +
           "NOT (b.endTime <= :startTime OR b.startTime >= :endTime)")
    List<Booking> findConflictingBookings(@Param("droneId") Long droneId, 
                                         @Param("startTime") LocalDateTime startTime, 
                                         @Param("endTime") LocalDateTime endTime);
    
    //For debugging - get all bookings by drone
    List<Booking> findByDroneId(Long droneId);
    
    // Find bookings by drone and status
    List<Booking> findByDroneIdAndStatus(Long droneId, BookingStatus status);
    
    // Find active bookings for a drone
    @Query("SELECT b FROM Booking b WHERE b.drone.id = :droneId AND b.status = 'CONFIRMED'")
    List<Booking> findActiveBookingsByDrone(@Param("droneId") Long droneId);
    
    // Find expired bookings
    @Query("SELECT b FROM Booking b WHERE b.endTime <= :currentTime AND b.status = 'CONFIRMED'")
    List<Booking> findExpiredBookings(@Param("currentTime") LocalDateTime currentTime);
    
    // Find bookings that need to be completed
    @Query("SELECT b FROM Booking b WHERE b.endTime <= :currentTime AND b.status IN ('CONFIRMED', 'PENDING')")
    List<Booking> findBookingsToComplete(@Param("currentTime") LocalDateTime currentTime);
}
