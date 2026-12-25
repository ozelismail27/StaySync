package com.staysync.controller.api;

import com.staysync.dto.RoomDtos;
import com.staysync.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomRestController {

    private final RoomService roomService;

    public RoomRestController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public List<RoomDtos.RoomResponse> listRooms() {
        return roomService.findAll().stream()
                .map(RoomDtos.RoomResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public RoomDtos.RoomResponse getRoom(@PathVariable Long id) {
        return RoomDtos.RoomResponse.from(roomService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDtos.RoomResponse createRoom(@Valid @RequestBody RoomDtos.RoomRequest request) {
        return RoomDtos.RoomResponse.from(roomService.createRoom(request));
    }

    @PatchMapping("/{id}/status")
    public RoomDtos.RoomResponse updateRoomStatus(
            @PathVariable Long id,
            @Valid @RequestBody RoomDtos.RoomStatusUpdateRequest request
    ) {
        return RoomDtos.RoomResponse.from(roomService.updateStatus(id, request.status()));
    }
}
