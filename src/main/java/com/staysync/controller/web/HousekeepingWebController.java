package com.staysync.controller.web;

import com.staysync.domain.enums.RoomStatus;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.ReceptionService;
import com.staysync.service.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/housekeeping")
public class HousekeepingWebController {

    private final RoomService roomService;
    private final ReceptionService receptionService;

    public HousekeepingWebController(RoomService roomService, ReceptionService receptionService) {
        this.roomService = roomService;
        this.receptionService = receptionService;
    }

    @GetMapping
    public String housekeepingBoard(
            @RequestParam(required = false) RoomStatus status,
            Model model
    ) {
        model.addAttribute("activePage", "housekeeping");
        model.addAttribute("rooms", roomService.filterRooms(null, status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("roomStatuses", RoomStatus.values());
        model.addAttribute("cleaningCount", roomService.countByStatus(RoomStatus.OUT_OF_CHECKOUT));
        model.addAttribute("maintenanceCount", roomService.countByStatus(RoomStatus.MAINTENANCE));
        model.addAttribute("availableCount", roomService.countByStatus(RoomStatus.AVAILABLE));
        return "housekeeping";
    }

    @PostMapping("/rooms/{id}/status")
    public String updateHousekeepingStatus(
            @PathVariable Long id,
            @RequestParam RoomStatus status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            var room = roomService.updateStatus(id, status);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Oda " + room.getRoomNumber() + " durumu " + room.getStatus() + " olarak güncellendi."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/housekeeping";
    }

    @PostMapping("/rooms/{id}/complete")
    public String completeCleaning(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            var room = receptionService.completeHousekeeping(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Oda " + room.getRoomNumber() + " temizliği tamamlandı ve AVAILABLE yapıldı."
            );
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/housekeeping";
    }
}
