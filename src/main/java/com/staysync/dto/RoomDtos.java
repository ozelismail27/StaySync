package com.staysync.dto;

import com.staysync.domain.entity.Room;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class RoomDtos {

    private RoomDtos() {
    }

    public record RoomRequest(
            @NotBlank(message = "Room number is required")
            String roomNumber,

            @NotNull(message = "Room type is required")
            RoomType roomType,

            @NotNull(message = "Base price is required")
            @DecimalMin(value = "0.01", message = "Base price must be positive")
            BigDecimal basePrice,

            @NotNull(message = "Capacity is required")
            @Min(value = 1, message = "Capacity must be at least 1")
            Integer capacity,

            RoomStatus status,
            Integer floor,
            String description
    ) {
    }

    public record RoomStatusUpdateRequest(
            @NotNull(message = "Room status is required")
            RoomStatus status
    ) {
    }

    public record RoomResponse(
            Long id,
            String roomNumber,
            RoomType roomType,
            BigDecimal basePrice,
            Integer capacity,
            RoomStatus status,
            Integer floor,
            String description
    ) {
        public static RoomResponse from(Room room) {
            return new RoomResponse(
                    room.getId(),
                    room.getRoomNumber(),
                    room.getRoomType(),
                    room.getBasePrice(),
                    room.getCapacity(),
                    room.getStatus(),
                    room.getFloor(),
                    room.getDescription()
            );
        }
    }
}
