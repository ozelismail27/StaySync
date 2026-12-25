package com.staysync.repository;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    Optional<Room> findByRoomNumber(String roomNumber);

    boolean existsByRoomNumber(String roomNumber);

    List<Room> findAllByOrderByRoomNumberAsc();

    List<Room> findByStatusOrderByRoomNumberAsc(RoomStatus status);

    List<Room> findByRoomTypeOrderByRoomNumberAsc(RoomType roomType);

    long countByStatus(RoomStatus status);
}
