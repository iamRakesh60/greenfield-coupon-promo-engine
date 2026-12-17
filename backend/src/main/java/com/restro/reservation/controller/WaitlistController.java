package com.restro.reservation.controller;

import com.restro.reservation.model.Reservation;
import com.restro.reservation.model.WaitlistEntry;
import com.restro.reservation.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waitlist")
@CrossOrigin
public class WaitlistController {

    private final ReservationService reservationService;

    public WaitlistController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<WaitlistEntry> list() {
        return reservationService.getWaitlistOrdered();
    }

    public static class PromoteRequest {
        public long tableId;
    }

    @PostMapping("/{id}/promote")
    public ResponseEntity<Reservation> promote(@PathVariable long id, @RequestBody PromoteRequest request) {
        try {
            Reservation reservation = reservationService.promoteFromWaitlist(id, request.tableId);
            return ResponseEntity.ok(reservation);
        } catch (ReservationService.NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (ReservationService.TableUnavailableException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    @GetMapping("/{id}/wait-time")
    public ResponseEntity<WaitTimeResponse> waitTime(@PathVariable long id) {
        try {
            int minutes = reservationService.estimateWaitMinutes(id);
            return ResponseEntity.ok(new WaitTimeResponse(id, minutes));
        } catch (ReservationService.NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    public record WaitTimeResponse(long waitlistId, int estimatedMinutes) {
    }
}
