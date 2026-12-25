package com.staysync.controller.web;

import com.staysync.dto.GuestDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.GuestService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/guests")
public class GuestWebController {

    private final GuestService guestService;

    public GuestWebController(GuestService guestService) {
        this.guestService = guestService;
    }

    @GetMapping
    public String listGuests(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long editId,
            Model model
    ) {
        model.addAttribute("activePage", "guests");
        model.addAttribute("query", query);
        model.addAttribute("guests", guestService.search(query));
        model.addAttribute("editingGuest", editId != null ? guestService.findById(editId) : null);
        return "guests";
    }

    @PostMapping
    public String createGuest(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String identityNumber,
            @RequestParam(required = false) String notes,
            RedirectAttributes redirectAttributes
    ) {
        try {
            var guest = guestService.createGuest(new GuestDtos.GuestRequest(
                    fullName, email, phone, identityNumber, notes
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Misafir '" + guest.getFullName() + "' eklendi.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/guests";
    }

    @PostMapping("/{id}/update")
    public String updateGuest(
            @PathVariable Long id,
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String identityNumber,
            @RequestParam(required = false) String notes,
            RedirectAttributes redirectAttributes
    ) {
        try {
            var guest = guestService.updateGuest(id, new GuestDtos.GuestRequest(
                    fullName, email, phone, identityNumber, notes
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Misafir '" + guest.getFullName() + "' güncellendi.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/guests";
    }
}
