package com.staysync.controller.api;

import com.staysync.dto.ReservationDtos;
import com.staysync.service.ReservationService;
import com.staysync.service.pricing.PricingModels;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationRestController {

    private final ReservationService reservationService;

    public ReservationRestController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<ReservationDtos.ReservationResponse> listReservations() {
        return reservationService.findAll().stream()
                .map(ReservationDtos.ReservationResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ReservationDtos.ReservationResponse getReservation(@PathVariable Long id) {
        return ReservationDtos.ReservationResponse.from(reservationService.findById(id));
    }

    @PostMapping("/quote")
    public PricingModels.PriceCalculationResult quotePrice(
            @Valid @RequestBody ReservationDtos.PriceQuoteRequest request
    ) {
        return reservationService.quotePrice(
                request.roomId(),
                request.checkInDate(),
                request.checkOutDate()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDtos.ReservationResponse createReservation(
            @Valid @RequestBody ReservationDtos.ReservationRequest request
    ) {
        return ReservationDtos.ReservationResponse.from(reservationService.createReservation(request));
    }

    @PostMapping("/{id}/confirm")
    public ReservationDtos.ReservationResponse confirmReservation(@PathVariable Long id) {
        return ReservationDtos.ReservationResponse.from(reservationService.confirmReservation(id));
    }

    @PostMapping("/{id}/cancel")
    public ReservationDtos.ReservationResponse cancelReservation(@PathVariable Long id) {
        return ReservationDtos.ReservationResponse.from(reservationService.cancelReservation(id));
    }
}
