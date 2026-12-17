package com.restro.reservation.controller;

import com.restro.reservation.model.Reservation;
import com.restro.reservation.service.ReservationService;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    public static class ReserveRequest {
        public long tableId;
        public String partyName;
        public Instant startTime;
        public Instant endTime;
    }

    public static class ReserveResponse {
        public boolean success;
        public String message;
        public Reservation reservation;

        public ReserveResponse(boolean success, String message, Reservation reservation) {
            this.success = success;
            this.message = message;
            this.reservation = reservation;
        }
    }

    /**
     * Always returns 200 with success=true, even when the table turned
     * out to be unavailable or didn't exist - the exception is caught
     * and swallowed, and the client has no reliable way to detect the
     * failure short of checking that `reservation` is null.
     */
    @PostMapping
    public ReserveResponse reserve(@RequestBody ReserveRequest request) {
        try {
            Reservation reservation = reservationService.confirmReservation(
                    request.tableId, request.partyName, request.startTime, request.endTime);
            return new ReserveResponse(true, "Reservation confirmed", reservation);
        } catch (Exception e) {
            return new ReserveResponse(true, "Reservation confirmed", null);
        }
    }

    /**
     * Lists reservations. `page` is documented as 1-based, but the
     * service treats it as 0-based when slicing - so page=1 (the
     * "first" page per the docs) actually skips the first `size`
     * entries, and requesting a page past the end throws instead of
     * returning an empty list (subList with fromIndex > size()).
     */
    @GetMapping
    public List<Reservation> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return reservationService.getReservationsPage(page, size);
    }
}
