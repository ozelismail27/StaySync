package com.staysync.service;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.dto.RoomDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomRepository.findAllByOrderByRoomNumberAsc();
    }

    @Transactional(readOnly = true)
    public List<Room> filterRooms(com.staysync.domain.enums.RoomType roomType, RoomStatus status) {
        return roomRepository.findAllByOrderByRoomNumberAsc().stream()
                .filter(room -> roomType == null || room.getRoomType() == roomType)
                .filter(room -> status == null || room.getStatus() == status)
                .toList();
    }

    @Transactional(readOnly = true)
    public Room findById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Room> findByStatus(RoomStatus status) {
        return roomRepository.findByStatusOrderByRoomNumberAsc(status);
    }

    @Transactional(readOnly = true)
    public long countByStatus(RoomStatus status) {
        return roomRepository.countByStatus(status);
    }

    @Transactional
    public Room createRoom(RoomDtos.RoomRequest request) {
        String normalizedNumber = request.roomNumber().trim().toUpperCase();
        if (roomRepository.existsByRoomNumber(normalizedNumber)) {
            throw new BusinessRuleException("Room number already exists: " + normalizedNumber);
        }

        Room room = new Room(
                normalizedNumber,
                request.roomType(),
                request.basePrice(),
                request.capacity(),
                request.status() != null ? request.status() : RoomStatus.AVAILABLE,
                request.floor(),
                request.description()
        );
        return roomRepository.save(room);
    }

    @Transactional
    public Room updateStatus(Long roomId, RoomStatus newStatus) {
        Room room = findById(roomId);
        if (room.getStatus() == RoomStatus.OCCUPIED && newStatus != RoomStatus.OCCUPIED) {
            throw new BusinessRuleException("Cannot manually change status of an OCCUPIED room. Perform check-out first.");
        }
        room.setStatus(newStatus);
        return roomRepository.save(room);
    }
}
