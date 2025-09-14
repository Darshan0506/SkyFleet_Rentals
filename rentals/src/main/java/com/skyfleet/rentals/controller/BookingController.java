package com.skyfleet.rentals.controller;

import com.skyfleet.rentals.dto.ApiResponse;
import com.skyfleet.rentals.dto.BookingRequestDTO;

import com.skyfleet.rentals.dto.BookingResponseDTO;
import com.skyfleet.rentals.dto.MyBookingsDTO;
import com.skyfleet.rentals.entity.Booking;
import com.skyfleet.rentals.service.BookingService;

import lombok.AllArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
@AllArgsConstructor
public class BookingController {

    
    private BookingService bookingService;

    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody BookingRequestDTO booking) {
    	bookingService.saveBooking(booking);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Booking Created"));
    }

    @GetMapping("/all/bookings")
    public ResponseEntity<List<BookingResponseDTO>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponseDTO> getBookingById(@PathVariable Long id) {
       return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/byCustomerId/{id}")
    public ResponseEntity<List<MyBookingsDTO>> getBookingByCustomerId(@PathVariable Long id) {
       return ResponseEntity.ok(bookingService.getBookingsByCustomerId(id));
    }
    
    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelBooking(@PathVariable Long id, @RequestBody(required = false) Map<String, String> request) {
        String reason = request != null ? request.get("reason") : "User requested cancellation";
        bookingService.cancelBooking(id, reason);
        return ResponseEntity.ok(new ApiResponse("Booking cancelled successfully"));
    }
    
    @GetMapping("/availability/{droneId}")
    public ResponseEntity<?> checkDroneAvailability(
            @PathVariable Long droneId,
            @RequestParam String startTime,
            @RequestParam String endTime) {
        try {
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);
            
            boolean isAvailable = bookingService.isDroneAvailableForPeriod(droneId, start, end);
            String status = bookingService.getDroneAvailabilityStatus(droneId, start, end);
            
            Map<String, Object> response = new HashMap<>();
            response.put("available", isAvailable);
            response.put("status", status);
            response.put("droneId", droneId);
            response.put("startTime", start);
            response.put("endTime", end);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse("Invalid time format or error: " + e.getMessage()));
        }
    }
    
}