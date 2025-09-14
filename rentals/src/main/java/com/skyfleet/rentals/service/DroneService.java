package com.skyfleet.rentals.service;

import com.skyfleet.rentals.dto.DroneRequestDTO;
import com.skyfleet.rentals.dto.DroneResponseDTO;
import com.skyfleet.rentals.entity.Drone;
import java.util.List;

public interface DroneService {
    DroneResponseDTO saveDrone(DroneRequestDTO drone);
    List<DroneResponseDTO> getAllDrones();
    DroneResponseDTO getDroneById(Long id);
    void deleteDrone(Long id);
    DroneResponseDTO updateDrone(Long id, DroneRequestDTO drone);
    
    // New method for real-time availability
    List<DroneResponseDTO> getAvailableDrones();
}