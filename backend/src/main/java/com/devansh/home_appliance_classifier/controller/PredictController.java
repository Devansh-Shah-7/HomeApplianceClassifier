package com.devansh.home_appliance_classifier.controller;

import com.devansh.home_appliance_classifier.dto.PredictionResponse;
import com.devansh.home_appliance_classifier.service.GradioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class PredictController {

    private final GradioService gradioService;

    @PostMapping("/predict")
    public ResponseEntity<PredictionResponse> predict(
            @RequestParam("image") MultipartFile imageFile) {
        try {
            log.info("Received image: {}, size: {} bytes",
                    imageFile.getOriginalFilename(), imageFile.getSize());

            PredictionResponse response = gradioService.classify(imageFile);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Prediction failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}