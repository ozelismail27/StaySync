package com.staysync.controller.web;

import com.staysync.domain.enums.ReservationStatus;
import com.staysync.dto.ReservationDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.GuestService;
import com.staysync.service.ReservationService;
import com.staysync.service.RoomService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/reservations")
public class ReservationWebController {

    private final ReservationService reservationService;
    private final RoomService roomService;
    private final GuestService guestService;

    public ReservationWebController(
            ReservationService reservationService,
            RoomService roomService,
            GuestService guestService
    ) {
        this.reservationService = reservationService;
        this.roomService = roomService;
        this.guestService = guestService;
    }

    @GetMapping
    public String listReservations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(required = false) String query,
            Model model
    ) {
        model.addAttribute("activePage", "reservations");
        model.addAttribute("reservations", reservationService.search(fromDate, toDate, status, query));
        model.addAttribute("statuses", ReservationStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("query", query);
        return "reservations";
    }

    @GetMapping("/new")
    public String newReservationForm(Model model) {
        model.addAttribute("activePage", "reservations-new");
        model.addAttribute("rooms", roomService.findAll());
        model.addAttribute("guests", guestService.findAll());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("tomorrow", LocalDate.now().plusDays(1));
        return "reservation-new";
    }

    @PostMapping
    public String createReservation(
            @RequestParam Long roomId,
            @RequestParam(required = false) Long guestId,
            @RequestParam(required = false) String guestName,
            @RequestParam(required = false) String guestEmail,
            @RequestParam(required = false) String guestPhone,
            @RequestParam Integer guestCount,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate,
            @RequestParam(defaultValue = "false") boolean confirmImmediately,
            @RequestParam(required = false) String notes,
            RedirectAttributes redirectAttributes
    ) {
        try {
            String resolvedName = guestName;
            String resolvedEmail = guestEmail;
            String resolvedPhone = guestPhone;
            if (guestId != null) {
                var existingGuest = guestService.findById(guestId);
                resolvedName = existingGuest.getFullName();
                resolvedEmail = existingGuest.getEmail();
                resolvedPhone = existingGuest.getPhone();
            } else if (resolvedName == null || resolvedName.isBlank() || resolvedEmail == null || resolvedEmail.isBlank()) {
                throw new BusinessRuleException("Lütfen kayıtlı bir misafir seçin veya yeni misafir adı/e-posta bilgisi girin.");
            }

            var created = reservationService.createReservation(new ReservationDtos.ReservationRequest(
                    roomId, guestId, resolvedName, resolvedEmail, resolvedPhone, guestCount,
                    checkInDate, checkOutDate, confirmImmediately, notes
            ));
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Rezervasyon " + created.getReservationCode() + " oluşturuldu. Toplam tutar: " + created.getTotalAmount()
            );
            return "redirect:/reservations";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/reservations/new";
        }
    }

    @PostMapping("/{id}/confirm")
    public String confirmReservation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var confirmed = reservationService.confirmReservation(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Rezervasyon " + confirmed.getReservationCode() + " onaylandı."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reservations";
    }

    @PostMapping("/{id}/cancel")
    public String cancelReservation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var cancelled = reservationService.cancelReservation(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Rezervasyon " + cancelled.getReservationCode() + " iptal edildi."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reservations";
    }
}
