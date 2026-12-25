package com.staysync.controller.web;

import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.service.PricingRuleService;
import com.staysync.service.ReservationService;
import com.staysync.service.RoomService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.EnumSet;

@Controller
public class DashboardController {

    private final RoomService roomService;
    private final ReservationService reservationService;
    private final PricingRuleService pricingRuleService;

    public DashboardController(
            RoomService roomService,
            ReservationService reservationService,
            PricingRuleService pricingRuleService
    ) {
        this.roomService = roomService;
        this.reservationService = reservationService;
        this.pricingRuleService = pricingRuleService;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        var rooms = roomService.findAll();
        long totalRooms = rooms.size();
        long occupiedCount = roomService.countByStatus(RoomStatus.OCCUPIED);
        long availableCount = roomService.countByStatus(RoomStatus.AVAILABLE);
        long cleaningCount = roomService.countByStatus(RoomStatus.OUT_OF_CHECKOUT);
        long maintenanceCount = roomService.countByStatus(RoomStatus.MAINTENANCE);

        double occupancyRate = totalRooms > 0
                ? Math.round((occupiedCount * 10000.0) / totalRooms) / 100.0
                : 0.0;

        var todayArrivals = reservationService.findTodayArrivals(today);
        var todayDepartures = reservationService.findTodayDepartures(today);

        model.addAttribute("activePage", "dashboard");
        model.addAttribute("today", today);
        model.addAttribute("rooms", rooms);
        model.addAttribute("totalRooms", totalRooms);
        model.addAttribute("occupancyRate", occupancyRate);
        model.addAttribute("availableCount", availableCount);
        model.addAttribute("occupiedCount", occupiedCount);
        model.addAttribute("cleaningCount", cleaningCount);
        model.addAttribute("maintenanceCount", maintenanceCount);
        model.addAttribute("todayArrivalsCount", todayArrivals.size());
        model.addAttribute("todayDeparturesCount", todayDepartures.size());
        model.addAttribute("activeReservations", reservationService.findByStatuses(
                EnumSet.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN)
        ));
        model.addAttribute("activeRuleCount", pricingRuleService.findAll().stream().filter(r -> r.isActive()).count());
        return "dashboard";
    }
}
