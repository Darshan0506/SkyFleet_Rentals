package com.skyfleet.rentals.service;

import com.skyfleet.rentals.custom_exceptions.ApiException;
import com.skyfleet.rentals.custom_exceptions.ResourceNotFoundException;
import com.skyfleet.rentals.dto.DroneRequestDTO;
import com.skyfleet.rentals.dto.DroneResponseDTO;
import com.skyfleet.rentals.entity.Drone;
import com.skyfleet.rentals.repository.DroneRepository;

import lombok.AllArgsConstructor;

import org.modelmapper.ModelMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
@AllArgsConstructor
public class DroneServiceImpl implements DroneService {

    
    private DroneRepository droneRepository;
    
    
    private ModelMapper modelMapper;

    @Override
    public DroneResponseDTO saveDrone(DroneRequestDTO drone) {
    	
    	if(!droneRepository.existsByModel(drone.getModel())) {
    		Drone entity = modelMapper.map(drone, Drone.class);
    		 droneRepository.save(entity);
    		 return modelMapper.map(entity, DroneResponseDTO.class);
    	}else {
    		throw new ApiException("This model Already Exists");
    	}
    }

    @Override
    public List<DroneResponseDTO> getAllDrones() {
    	return droneRepository.findAll().stream().map(entity-> modelMapper.map(entity, DroneResponseDTO.class)).toList();
    	
    }

    @Override
    public DroneResponseDTO getDroneById(Long id) {
      Drone entity= droneRepository.findById(id).orElseThrow(()-> new ApiException("Drone Not Exists"));
        return modelMapper.map(entity, DroneResponseDTO.class);
    }

    @Override
    public void deleteDrone(Long id) {
    	if(droneRepository.existsById(id))
    		 droneRepository.deleteById(id);
    	else
    		throw new ApiException("Drone Dosen't Exists");
    	
       
    }

	@Override
	public DroneResponseDTO updateDrone(Long id, DroneRequestDTO drone) {
		//checking if drone exists, else throwing custom exception
		Drone existingDrone = droneRepository.findById(id)
				.orElseThrow(()->new ResourceNotFoundException("Drone not found with this id"+id));
		
		//mapping the request dto(updated drone details) with already existing drone
		modelMapper.map(drone, existingDrone);
		
		//ensuring the id doesn't change during mapping
		existingDrone.setId(id);
		
		// Handle the BigDecimal conversion for pricePerHour 
	    // (since DTO uses Double and Entity uses BigDecimal)
	    if (drone.getPricePerHour() != null) {
	        existingDrone.setPricePerHour(BigDecimal.valueOf(drone.getPricePerHour()));
	    }
	    
	    //storing and saving the updated drone
	    Drone updatedDrone = droneRepository.save(existingDrone);
	    
		//returning the drone to controller
		return modelMapper.map(updatedDrone, DroneResponseDTO.class);
	}
	
	@Override
	public List<DroneResponseDTO> getAvailableDrones() {
		// Get all drones and filter by availability status
		List<Drone> allDrones = droneRepository.findAll();
		return allDrones.stream()
			.filter(drone -> drone.getStatus() == com.skyfleet.rentals.entity.DroneStatus.AVAILABLE)
			.map(drone -> modelMapper.map(drone, DroneResponseDTO.class))
			.toList();
	}
}