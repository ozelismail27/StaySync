package com.staysync.controller.web;

import com.staysync.domain.entity.Amenity;
import com.staysync.repository.AmenityRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/amenities")
public class AmenityWebController {

    private final AmenityRepository amenityRepository;

    public AmenityWebController(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }

    @GetMapping
    public String listAmenities(Model model) {
        model.addAttribute("activePage", "amenities");
        model.addAttribute("amenities", amenityRepository.findAll());
        return "amenities";
    }

    @PostMapping
    public String createAmenity(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        String trimmed = name.trim();
        if (amenityRepository.findByNameIgnoreCase(trimmed).isPresent()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Olanak zaten mevcut: " + trimmed);
            return "redirect:/amenities";
        }
        amenityRepository.save(new Amenity(trimmed, description));
        redirectAttributes.addFlashAttribute("successMessage", "Olanak '" + trimmed + "' eklendi.");
        return "redirect:/amenities";
    }

    @PostMapping("/{id}/delete")
    public String deleteAmenity(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        amenityRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Oda olanağı silindi.");
        return "redirect:/amenities";
    }
}
