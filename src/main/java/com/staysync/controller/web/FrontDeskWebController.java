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

import java.time.LocalDate;
import java.util.EnumSet;

@Controller
@RequestMapping("/front-desk")
public class FrontDeskWebController {

    private final ReservationService reservationService;
    private final ReceptionService receptionService;
    private final RoomService roomService;

    public FrontDeskWebController(
            ReservationService reservationService,
            ReceptionService receptionService,
            RoomService roomService
    ) {
        this.reservationService = reservationService;
        this.receptionService = receptionService;
        this.roomService = roomService;
    }

    @GetMapping
    public String frontDesk(Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("activePage", "front-desk");
        model.addAttribute("today", today);
        model.addAttribute("todayArrivals", reservationService.findTodayArrivals(today));
        model.addAttribute("todayDepartures", reservationService.findTodayDepartures(today));
        model.addAttribute("readyForCheckIn", reservationService.findByStatuses(EnumSet.of(ReservationStatus.CONFIRMED)));
        model.addAttribute("checkedInGuests", reservationService.findByStatuses(EnumSet.of(ReservationStatus.CHECKED_IN)));
        model.addAttribute("housekeepingRooms", roomService.findByStatus(RoomStatus.OUT_OF_CHECKOUT));
        return "front-desk";
    }

    @PostMapping("/reservations/{id}/check-in")
    public String checkIn(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var res = receptionService.checkIn(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    res.getGuestName() + " için Oda " + res.getRoom().getRoomNumber() + " Check-In işlemi tamamlandı."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/front-desk";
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
                    res.getGuestName() + " Check-Out tamamlandı. Oda " + res.getRoom().getRoomNumber()
                            + " durumu: " + res.getRoom().getStatus() + "."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/front-desk";
    }
}
