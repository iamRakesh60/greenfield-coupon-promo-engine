package com.restro.reservation.controller;

import com.restro.reservation.model.Table;
import com.restro.reservation.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tables")
@CrossOrigin
public class TableController {

    private final ReservationService reservationService;

    public TableController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<Table> list() {
        return reservationService.getAllTables();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Table> getOne(@PathVariable long id) {
        try {
            return ResponseEntity.ok(reservationService.getTableById(id));
        } catch (ReservationService.NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PostMapping("/{id}/seated")
    public ResponseEntity<Table> markSeated(@PathVariable long id) {
        try {
            return ResponseEntity.ok(reservationService.markSeated(id));
        } catch (ReservationService.NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
