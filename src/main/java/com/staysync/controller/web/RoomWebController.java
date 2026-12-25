package com.staysync.controller.web;

import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.RoomDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.ReservationService;
import com.staysync.service.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/rooms")
public class RoomWebController {

    private final RoomService roomService;
    private final ReservationService reservationService;

    public RoomWebController(RoomService roomService, ReservationService reservationService) {
        this.roomService = roomService;
        this.reservationService = reservationService;
    }

    @GetMapping
    public String listRooms(
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) RoomStatus status,
            Model model
    ) {
        model.addAttribute("activePage", "rooms");
        model.addAttribute("rooms", roomService.filterRooms(roomType, status));
        model.addAttribute("selectedRoomType", roomType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("roomTypes", RoomType.values());
        model.addAttribute("roomStatuses", RoomStatus.values());
        return "rooms";
    }

    @GetMapping("/{id}")
    public String roomDetails(@PathVariable Long id, Model model) {
        var room = roomService.findById(id);
        var reservations = reservationService.findByRoomId(id);

        model.addAttribute("activePage", "rooms");
        model.addAttribute("room", room);
        model.addAttribute("reservations", reservations);
        model.addAttribute("roomStatuses", RoomStatus.values());
        return "room-detail";
    }

    @PostMapping
    public String createRoom(
            @RequestParam String roomNumber,
            @RequestParam RoomType roomType,
            @RequestParam BigDecimal basePrice,
            @RequestParam Integer capacity,
            @RequestParam(required = false) Integer floor,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        try {
            roomService.createRoom(new RoomDtos.RoomRequest(
                    roomNumber, roomType, basePrice, capacity, RoomStatus.AVAILABLE, floor, description
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Oda " + roomNumber + " başarıyla oluşturuldu.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam RoomStatus status,
            @RequestParam(required = false, defaultValue = "/rooms") String redirectTo,
            RedirectAttributes redirectAttributes
    ) {
        try {
            roomService.updateStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Oda durumu " + status + " olarak güncellendi.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + (redirectTo.startsWith("/rooms") ? redirectTo : "/rooms");
    }
}
