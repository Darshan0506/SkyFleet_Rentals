package com.skyfleet.rentals.service;

import com.skyfleet.rentals.custom_exceptions.ApiException;
import com.skyfleet.rentals.dto.BookingRequestDTO;
import com.skyfleet.rentals.dto.BookingResponseDTO;
import com.skyfleet.rentals.dto.MyBookingsDTO;
import com.skyfleet.rentals.entity.Booking;
import com.skyfleet.rentals.entity.BookingStatus;
import com.skyfleet.rentals.entity.DeliveryStatus;
import com.skyfleet.rentals.entity.Drone;
import com.skyfleet.rentals.entity.DroneStatus;
import com.skyfleet.rentals.entity.Payment;
import com.skyfleet.rentals.entity.Penalty;
import com.skyfleet.rentals.entity.PenaltyReasonStatus;
import com.skyfleet.rentals.entity.Undertaking;
import com.skyfleet.rentals.entity.User;
import com.skyfleet.rentals.repository.BookingRepository;
import com.skyfleet.rentals.repository.DroneRepository;
import com.skyfleet.rentals.repository.PaymentRepository;
import com.skyfleet.rentals.repository.PenaltyRepository;
import com.skyfleet.rentals.repository.UndertakingRepository;
import com.skyfleet.rentals.repository.UserRepository;

import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@AllArgsConstructor
public class BookingServiceImpl implements BookingService {

    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private DroneRepository droneRepository;
    private UndertakingRepository undertakingRespository;
    private PaymentRepository paymentRepository;
    private PenaltyRepository penaltyRepository;
    private ModelMapper modelMapper;
    private UndertakingServiceImpl undertakingServiceImpl;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BookingResponseDTO saveBooking(BookingRequestDTO booking) {
        try {
            // Validate booking times first
            validateBookingTimes(booking.getStartTime(), booking.getEndTime());
            
            // Get user and drone
            User user = userRepository.findById(booking.getUserId())
                .orElseThrow(() -> new ApiException("No Such User..!"));
            Drone drone = droneRepository.findById(booking.getDroneId())
                .orElseThrow(() -> new ApiException("No Such Drone Found..!"));
            
            // Check drone availability
            validateDroneAvailability(booking.getDroneId(), booking.getStartTime(), booking.getEndTime());
            
            // Check if undertaking is accepted
            if (!booking.isUndertakingIsAccepted()) {
                throw new ApiException("Undertaking Not Accepted..!");
            }
            
            // Get undertaking templates
            List<Undertaking> undertakingList = undertakingRespository.findDistinctByDamageClauseText();
            List<Undertaking> newUndertaking = new ArrayList<>();
            
            // Create booking
            Booking book = new Booking();
            user.setAddress(booking.getAddress());
            book.setUser(user);
            book.setDrone(drone);
            book.setDeliveryDateTime(LocalDateTime.now().plusDays(3));
            book.setStartTime(booking.getStartTime());
            book.setEndTime(booking.getEndTime());
            book.setStatus(BookingStatus.CONFIRMED);
            book.setDeliverStatus(DeliveryStatus.PENDING);
            
            // Calculate total amount (base rental + security deposit)
            calculateTotalAmount(book);

         // Calculate security deposit BEFORE creating undertakings
            BigDecimal securityDeposit = BigDecimal.ZERO;
            if (!undertakingList.isEmpty()) {
                securityDeposit = undertakingServiceImpl.calculateSecurityDeposit(book.getDrone().getDronePrice());
                book.setTotalAmount(book.getTotalAmount().add(securityDeposit));
                
                System.out.println("Drone price: " + book.getDrone().getDronePrice());
                System.out.println("Calculated security deposit: " + securityDeposit);
                System.out.println("Total amount after deposit: " + book.getTotalAmount());
            }

            // Create undertakings with full deposit amount
            for (Undertaking template : undertakingList) {
                Undertaking newEntity = new Undertaking();
                newEntity.setBooking(book);
                newEntity.setDamageClauseText(template.getDamageClauseText());
                newEntity.setIsAccepted(true);
                newEntity.setDepositAmount(securityDeposit); // ✅ Set the FULL deposit amount
                newEntity.setUpdatedOn(LocalDateTime.now());
                newUndertaking.add(newEntity);
            }


            
            // Update drone status to BOOKED
            drone.setStatus(DroneStatus.BOOKED);
            
            // Save all entities in transaction
            userRepository.save(user);
            droneRepository.save(drone);
            bookingRepository.save(book);
            undertakingRespository.saveAll(newUndertaking);
            
            // Map response
            BookingResponseDTO rs = modelMapper.map(book, BookingResponseDTO.class);
            rs.setUserId(user.getId());
            rs.setDroneId(drone.getId());
            
            return rs;
        } catch (Exception e) {
            // Transaction will rollback automatically
            throw new ApiException("Failed to create booking: " + e.getMessage());
        }
    }
    
    /**
     * Validate booking times
     */
    private void validateBookingTimes(LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime now = LocalDateTime.now();
        
        if (startTime == null || endTime == null) {
            throw new ApiException("Start time and end time are required");
        }
        
        if (startTime.isBefore(now)) {
            throw new ApiException("Start time must be in the future");
        }
        
        if (endTime.isBefore(startTime)) {
            throw new ApiException("End time must be after start time");
        }
        
        Duration duration = Duration.between(startTime, endTime);
        if (duration.toHours() < 1) {
            throw new ApiException("Minimum booking duration is 1 hour");
        }
        
        if (duration.toDays() > 30) {
            throw new ApiException("Maximum booking duration is 30 days");
        }
    }
    
    /**
     * Validate drone availability for the given time period
     */
    private synchronized void validateDroneAvailability(Long droneId, LocalDateTime startTime, LocalDateTime endTime) {
        System.out.println("VALIDATION DEBUG for Drone " + droneId);
        System.out.println("New booking time: " + startTime + " to " + endTime);
        
        // Get ALL bookings for this drone (for debugging)
        List<Booking> allBookings = bookingRepository.findByDroneId(droneId);
        System.out.println("   Total bookings for drone: " + allBookings.size());
        allBookings.forEach(b -> 
            System.out.println("   - ALL: ID " + b.getId() + ", " + b.getStartTime() + " to " + b.getEndTime() + ", Status: " + b.getStatus())
        );
        
        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(droneId, startTime, endTime);
        
        System.out.println("   Conflicting bookings found: " + conflictingBookings.size());
        conflictingBookings.forEach(b -> 
            System.out.println("   - CONFLICT: ID " + b.getId() + ", " + b.getStartTime() + " to " + b.getEndTime() + ", Status: " + b.getStatus())
        );
        
        if (!conflictingBookings.isEmpty()) {
            String conflicts = conflictingBookings.stream()
                .map(b -> "Booking #" + b.getId() + " (" + b.getStartTime() + " - " + b.getEndTime() + ", Status: " + b.getStatus() + ")")
                .collect(Collectors.joining(", "));
                
            throw new ApiException("Drone unavailable! Conflicts with: " + conflicts);
        }
        
        System.out.println("No conflicts found - booking allowed");
    }


    
    /**
     * Check if drone is available for a specific time period
     * This method provides real-time availability checking
     */
    public boolean isDroneAvailableForPeriod(Long droneId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(droneId, startTime, endTime);
        return conflictingBookings.isEmpty();
    }
    
    /**
     * Get drone availability status for a specific time period
     * Returns detailed availability information
     */
    public String getDroneAvailabilityStatus(Long droneId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Booking> conflictingBookings = bookingRepository.findConflictingBookings(droneId, startTime, endTime);
        
        if (conflictingBookings.isEmpty()) {
            return "AVAILABLE";
        } else {
            return "BOOKED - " + conflictingBookings.size() + " conflicting booking(s)";
        }
    }
    

    @Override
    public List<BookingResponseDTO> getAllBookings() {
        List<Booking> entities = bookingRepository.findAll();
        return entities.stream().map(e -> {
            BookingResponseDTO rs = modelMapper.map(e, BookingResponseDTO.class);
            rs.setUserId(e.getUser().getId());
            rs.setDroneId(e.getDrone().getId());
            return rs;
        }).toList();
    }

    @Override
    public BookingResponseDTO getBookingById(Long id) {
        Booking entity = bookingRepository.findById(id)
            .orElseThrow(() -> new ApiException("Booking_id not Found..!"));
        
        BookingResponseDTO rs = modelMapper.map(entity, BookingResponseDTO.class);
        rs.setUserId(entity.getUser().getId());
        rs.setDroneId(entity.getDrone().getId());
        return rs;
    }

    @Override
    public List<MyBookingsDTO> getBookingsByCustomerId(Long id) throws RuntimeException {
        if (id == null) {
            throw new ApiException("User Id Cannot Be Null");
        }
        
        List<MyBookingsDTO> entities = bookingRepository.getBookingsByCustomerId(id).stream().map((entity) -> {
            MyBookingsDTO m = modelMapper.map(entity, MyBookingsDTO.class);
            return m;
        }).toList();
        
        return entities;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBooking(Long id) {
        try {
            Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ApiException("Booking_id not Found ..!"));
            
            // Update drone status back to AVAILABLE if no other active bookings
            updateDroneStatusForBooking(booking.getDrone(), booking.getStatus(), BookingStatus.CANCELLED);
            
            bookingRepository.deleteById(id);
        } catch (Exception e) {
            throw new ApiException("Failed to delete booking: " + e.getMessage());
        }
    }

    @Override
    public void calculateTotalAmount(Booking booking) {
        Drone drone = booking.getDrone();
        Duration duration = Duration.between(booking.getStartTime(), booking.getEndTime());
        BigDecimal total = BigDecimal.valueOf(Math.ceil(duration.toMinutes() / 60.0) * drone.getPricePerHour().doubleValue());
        booking.setTotalAmount(total);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBookingStatus(Long id, String status) {
        try {
            Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ApiException("Booking not found"));
            
            BookingStatus newStatus = BookingStatus.valueOf(status.toUpperCase());
            BookingStatus oldStatus = booking.getStatus();
            
            booking.setStatus(newStatus);
            bookingRepository.save(booking);
            
            // Update drone status based on booking status
            updateDroneStatusForBooking(booking.getDrone(), oldStatus, newStatus);
        } catch (IllegalArgumentException e) {
            throw new ApiException("Invalid booking status: " + status);
        } catch (Exception e) {
            throw new ApiException("Failed to update booking status: " + e.getMessage());
        }
    }
    
    /**
     * Update drone status based on booking status changes
     * This method now properly handles time-based availability
     */
    private void updateDroneStatusForBooking(Drone drone, BookingStatus oldStatus, BookingStatus newStatus) {
        // Always recalculate drone status based on current active bookings
        updateDroneStatusBasedOnActiveBookings(drone);
    }
    
    /**
     * Update drone status based on current active bookings
     * This ensures the drone status reflects actual availability
     */
    private void updateDroneStatusBasedOnActiveBookings(Drone drone) {
        List<Booking> activeBookings = bookingRepository.findActiveBookingsByDrone(drone.getId());
        
        if (activeBookings.isEmpty()) {
            // No active bookings - drone is available
            drone.setStatus(DroneStatus.AVAILABLE);
        } else {
            // Has active bookings - check if it's available for any time period
            LocalDateTime now = LocalDateTime.now();
            boolean hasCurrentBooking = activeBookings.stream()
                .anyMatch(booking -> 
                    booking.getStartTime().isBefore(now) && 
                    booking.getEndTime().isAfter(now)
                );
            
            if (hasCurrentBooking) {
                // Currently being used
                drone.setStatus(DroneStatus.BOOKED);
            } else {
                // Has future bookings but not currently in use
                // Keep as AVAILABLE but with time restrictions
                drone.setStatus(DroneStatus.AVAILABLE);
            }
        }
        
        droneRepository.save(drone);
    }
    
    /**
     * Cancel booking with penalty calculation
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelBooking(Long bookingId, String reason) {
        try {
            Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException("Booking not found"));
            
            // Check cancellation policy
            LocalDateTime now = LocalDateTime.now();
            long hoursUntilStart = Duration.between(now, booking.getStartTime()).toHours();
            
            if (hoursUntilStart < 24) {
                // Apply cancellation penalty
                Penalty penalty = new Penalty();
                penalty.setBooking(booking);
                penalty.setPenaltyReason(PenaltyReasonStatus.CANCELLATION);
                penalty.setPenaltyStatus(com.skyfleet.rentals.entity.PenaltyStatus.PENDING);
                
                // Calculate cancellation fee (20% of total amount)
                BigDecimal cancellationFee = booking.getTotalAmount().multiply(BigDecimal.valueOf(0.20));
                penalty.setPenaltyAmount(cancellationFee);
                
                penaltyRepository.save(penalty);
            }
            
            booking.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);
            
            // Update drone status
            updateDroneStatusForBooking(booking.getDrone(), booking.getStatus(), BookingStatus.CANCELLED);
        } catch (Exception e) {
            throw new ApiException("Failed to cancel booking: " + e.getMessage());
        }
    }
    
    /**
     * Process expired bookings automatically (runs every hour)
     */
    @Scheduled(fixedRate = 10000) // Run every hour
    public void processExpiredBookings() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<Booking> expiredBookings = bookingRepository.findBookingsToComplete(now);
            
            for (Booking booking : expiredBookings) {
                if (booking.getStatus() == BookingStatus.CONFIRMED) {
                    // For now, automatically complete expired bookings
                    // In a real system, you might want to check if drone was actually returned
                    booking.setStatus(BookingStatus.COMPLETED);
                    updateDroneStatusForBooking(booking.getDrone(), BookingStatus.CONFIRMED, BookingStatus.COMPLETED);
                    bookingRepository.save(booking);
                }
            }
        } catch (Exception e) {
            // Log error but don't throw exception to avoid breaking the scheduler
            System.err.println("Error processing expired bookings: " + e.getMessage());
        }
    }
    
    /**
     * Update all drone statuses based on current bookings (runs every 30 minutes)
     * This ensures drone statuses are always accurate
     */
    @Scheduled(fixedRate = 5000) // Run every 30 minutes
    public void updateAllDroneStatuses() {
        try {
            List<Drone> allDrones = droneRepository.findAll();
            for (Drone drone : allDrones) {
                updateDroneStatusBasedOnActiveBookings(drone);
            }
        } catch (Exception e) {
            // Log error but don't throw exception to avoid breaking the scheduler
            System.err.println("Error updating drone statuses: " + e.getMessage());
        }
    }
}