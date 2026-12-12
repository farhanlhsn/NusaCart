package com.TryCatch.NusaCart.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.TrackingCreateDTO;
import com.TryCatch.NusaCart.dto.TrackingDTO;
import com.TryCatch.NusaCart.service.TrackingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Baca: pembeli pesanan atau seller pemilik toko. Tulis: hanya seller pemilik toko. */
@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;

    @PostMapping("/{orderId}")
    public Map<String, String> addTracking(@PathVariable Long orderId, @Valid @RequestBody TrackingCreateDTO body) {
        trackingService.addTracking(orderId, body.getStatus(), body.getDescription());
        return Map.of("message", "Info pelacakan ditambahkan");
    }

    /** Riwayat tracking dari yang paling awal. */
    @GetMapping("/{orderId}")
    public List<TrackingDTO> getTrackingByOrder(@PathVariable Long orderId) {
        return trackingService.getTrackingByOrderId(orderId);
    }
}
