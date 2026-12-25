package com.staysync.controller.api;

import com.staysync.dto.ReservationDtos;
import com.staysync.dto.RoomDtos;
import com.staysync.service.ReceptionService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reception")
public class ReceptionRestController {

    private final ReceptionService receptionService;

    public ReceptionRestController(ReceptionService receptionService) {
        this.receptionService = receptionService;
    }

    @PostMapping("/reservations/{id}/check-in")
    public ReservationDtos.ReservationResponse checkIn(@PathVariable Long id) {
        return ReservationDtos.ReservationResponse.from(receptionService.checkIn(id));
    }

    @PostMapping("/reservations/{id}/check-out")
    public ReservationDtos.ReservationResponse checkOut(
            @PathVariable Long id,
            @RequestBody(required = false) ReservationDtos.CheckOutRequest request
    ) {
        boolean requiresCleaning = request == null || request.requiresCleaning();
        return ReservationDtos.ReservationResponse.from(receptionService.checkOut(id, requiresCleaning));
    }

    @PostMapping("/rooms/{roomId}/housekeeping-complete")
    public RoomDtos.RoomResponse completeHousekeeping(@PathVariable Long roomId) {
        return RoomDtos.RoomResponse.from(receptionService.completeHousekeeping(roomId));
    }
}
