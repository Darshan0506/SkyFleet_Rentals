package com.skyfleet.rentals.service;

import com.skyfleet.rentals.dto.BookingRequestDTO;
import com.skyfleet.rentals.dto.BookingResponseDTO;
import com.skyfleet.rentals.dto.MyBookingsDTO;
import com.skyfleet.rentals.entity.Booking;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingService {
    BookingResponseDTO saveBooking(BookingRequestDTO booking);
    List<BookingResponseDTO> getAllBookings();
    BookingResponseDTO getBookingById(Long id);
    void deleteBooking(Long id);
    void calculateTotalAmount(Booking booking);
    void updateBookingStatus(Long id, String status);
    void cancelBooking(Long bookingId, String reason);
    
    // New methods for time-based availability
    boolean isDroneAvailableForPeriod(Long droneId, LocalDateTime startTime, LocalDateTime endTime);
    String getDroneAvailabilityStatus(Long droneId, LocalDateTime startTime, LocalDateTime endTime);
    
    List<MyBookingsDTO> getBookingsByCustomerId(Long id);
    
}