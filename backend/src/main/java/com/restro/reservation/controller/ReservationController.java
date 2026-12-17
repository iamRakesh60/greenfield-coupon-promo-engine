package com.restro.reservation.controller;

import com.restro.reservation.model.Reservation;
import com.restro.reservation.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    @PostMapping
    public ResponseEntity<ReserveResponse> reserve(@RequestBody ReserveRequest request) {
        if (request.startTime == null || request.endTime == null || !request.startTime.isBefore(request.endTime)) {
            return failure(HttpStatus.BAD_REQUEST, "startTime and endTime are required, and startTime must be first");
        }
        try {
            Reservation reservation = reservationService.confirmReservation(
                    request.tableId, request.partyName, request.startTime, request.endTime);
            return ResponseEntity.ok(new ReserveResponse(true, "Reservation confirmed", reservation));
        } catch (ReservationService.TableUnavailableException e) {
            return failure(HttpStatus.CONFLICT, e.getMessage());
        } catch (ReservationService.NoSuchElementException e) {
            return failure(HttpStatus.NOT_FOUND, e.getMessage());
        }
    }

    private static ResponseEntity<ReserveResponse> failure(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ReserveResponse(false, message, null));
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
