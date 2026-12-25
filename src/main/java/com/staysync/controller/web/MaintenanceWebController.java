package com.staysync.controller.web;

import com.staysync.repository.MaintenanceTicketRepository;
import com.staysync.service.OperationsService;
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
@RequestMapping("/maintenance")
public class MaintenanceWebController {

    private final MaintenanceTicketRepository maintenanceTicketRepository;
    private final OperationsService operationsService;
    private final RoomService roomService;

    public MaintenanceWebController(
            MaintenanceTicketRepository maintenanceTicketRepository,
            OperationsService operationsService,
            RoomService roomService
    ) {
        this.maintenanceTicketRepository = maintenanceTicketRepository;
        this.operationsService = operationsService;
        this.roomService = roomService;
    }

    @GetMapping
    public String listTickets(Model model) {
        model.addAttribute("activePage", "maintenance");
        model.addAttribute("tickets", maintenanceTicketRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("rooms", roomService.findAll());
        return "maintenance";
    }

    @PostMapping
    public String createTicket(
            @RequestParam Long roomId,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "MEDIUM") String priority,
            RedirectAttributes redirectAttributes
    ) {
        operationsService.createMaintenanceTicket(roomId, title.trim(), description, priority);
        redirectAttributes.addFlashAttribute("successMessage", "Bakım talebi oluşturuldu.");
        return "redirect:/maintenance";
    }

    @PostMapping("/{id}/resolve")
    public String resolveTicket(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        operationsService.resolveMaintenanceTicket(id);
        redirectAttributes.addFlashAttribute("successMessage", "Bakım talebi çözüldü olarak işaretlendi.");
        return "redirect:/maintenance";
    }
}
