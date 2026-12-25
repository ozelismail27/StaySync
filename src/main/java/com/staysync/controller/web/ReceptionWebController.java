package com.staysync.controller.web;

import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.ReceptionService;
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

import java.util.EnumSet;

@Controller
@RequestMapping("/reception")
public class ReceptionWebController {

    private final ReservationService reservationService;
    private final ReceptionService receptionService;
    private final RoomService roomService;

    public ReceptionWebController(
            ReservationService reservationService,
            ReceptionService receptionService,
            RoomService roomService
    ) {
        this.reservationService = reservationService;
        this.receptionService = receptionService;
        this.roomService = roomService;
    }

    @GetMapping
    public String receptionDesk(Model model) {
        model.addAttribute("activePage", "reception");
        model.addAttribute("readyForCheckIn", reservationService.findByStatuses(EnumSet.of(ReservationStatus.CONFIRMED)));
        model.addAttribute("checkedInGuests", reservationService.findByStatuses(EnumSet.of(ReservationStatus.CHECKED_IN)));
        model.addAttribute("housekeepingRooms", roomService.findByStatus(RoomStatus.OUT_OF_CHECKOUT));
        return "reception";
    }

    @PostMapping("/reservations/{id}/check-in")
    public String checkIn(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var res = receptionService.checkIn(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Checked in " + res.getGuestName() + " to Room " + res.getRoom().getRoomNumber() + "."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reception";
    }

    @PostMapping("/reservations/{id}/check-out")
    public String checkOut(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean requiresCleaning,
            RedirectAttributes redirectAttributes
    ) {
        try {
            var res = receptionService.checkOut(id, requiresCleaning);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Checked out " + res.getGuestName() + ". Room " + res.getRoom().getRoomNumber()
                            + " is now " + res.getRoom().getStatus() + "."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reception";
    }

    @PostMapping("/rooms/{roomId}/housekeeping-complete")
    public String completeHousekeeping(@PathVariable Long roomId, RedirectAttributes redirectAttributes) {
        try {
            var room = receptionService.completeHousekeeping(roomId);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Room " + room.getRoomNumber() + " marked AVAILABLE after housekeeping."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reception";
    }
}
