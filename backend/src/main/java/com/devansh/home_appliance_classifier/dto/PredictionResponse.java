package com.devansh.home_appliance_classifier.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PredictionResponse {
    private String topLabel;
    private double topConfidence;
    private List<LabelScore> allPredictions;
    private String statusMessage;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LabelScore {
        private String label;
        private double confidence;
    }
}