package com.devansh.home_appliance_classifier.service;

import com.devansh.home_appliance_classifier.dto.PredictionResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class GradioService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String HF_SPACE_URL =
            "https://crash847-homeapplianceclassifier.hf.space";

    public PredictionResponse classify(MultipartFile imageFile) throws Exception {

        // ── Step 1: Upload the image to HF Space ──
        String uploadUrl = HF_SPACE_URL + "/gradio_api/upload";

        HttpHeaders uploadHeaders = new HttpHeaders();
        uploadHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> uploadBody = new LinkedMultiValueMap<>();
        uploadBody.add("files", new ByteArrayResource(imageFile.getBytes()) {
            @Override
            public String getFilename() {
                return imageFile.getOriginalFilename() != null
                        ? imageFile.getOriginalFilename() : "image.jpg";
            }
        });

        HttpEntity<MultiValueMap<String, Object>> uploadRequest =
                new HttpEntity<>(uploadBody, uploadHeaders);

        ResponseEntity<String> uploadResponse =
                restTemplate.postForEntity(uploadUrl, uploadRequest, String.class);

        log.info("Upload response: {}", uploadResponse.getBody());

        // Response is a JSON array: ["/tmp/gradio/abc123/image.jpg"]
        JsonNode uploadJson = objectMapper.readTree(uploadResponse.getBody());
        String tempPath = uploadJson.get(0).asText();
        log.info("Uploaded to temp path: {}", tempPath);

        // ── Step 2: Call predict with the temp file path ──
        String predictUrl = HF_SPACE_URL + "/gradio_api/call/predict_image";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> fileRef = new HashMap<>();
        fileRef.put("path", tempPath);
        fileRef.put("url", HF_SPACE_URL + "/gradio_api/file=" + tempPath);
        fileRef.put("orig_name", imageFile.getOriginalFilename());
        fileRef.put("mime_type", imageFile.getContentType());

        Map<String, Object> body = Map.of("data", List.of(fileRef));
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        ResponseEntity<String> postResponse =
                restTemplate.postForEntity(predictUrl, request, String.class);

        log.info("POST status: {}", postResponse.getStatusCode());
        log.info("POST body: {}", postResponse.getBody());

        JsonNode postJson = objectMapper.readTree(postResponse.getBody());
        String eventId = postJson.get("event_id").asText();
        log.info("Got event_id: {}", eventId);

        // ── Step 3: Get the result ──
        String resultUrl = predictUrl + "/" + eventId;
        ResponseEntity<String> resultResponse =
                restTemplate.getForEntity(resultUrl, String.class);

        String rawBody = resultResponse.getBody();
        log.info("Raw Gradio response: {}", rawBody);

        return parseGradioResponse(rawBody);
    }

    private PredictionResponse parseGradioResponse(String raw) throws Exception {

        // Find the last "data: " line (SSE format)
        String dataLine = null;
        for (String line : raw.split("\n")) {
            if (line.startsWith("data: ")) {
                dataLine = line.substring("data: ".length()).trim();
            }
        }

        if (dataLine == null || dataLine.isEmpty() || dataLine.equals("null")) {
            throw new RuntimeException("Gradio returned an error. Full response:\n" + raw);
        }

        log.info("Parsing data line: {}", dataLine);

        // data[0] = gr.Label  → {"label": "Washing Machine", "confidences": [{...}]}
        // data[1] = gr.Text   → "Detected: Washing Machine"
        JsonNode root = objectMapper.readTree(dataLine);
        JsonNode labelOutput = root.get(0);
        String statusText = root.get(1).asText();

        log.info("Status from model: {}", statusText);

        String topLabel = labelOutput.get("label").asText();
        JsonNode confidences = labelOutput.get("confidences");

        List<PredictionResponse.LabelScore> allScores = new ArrayList<>();
        if (confidences != null) {
            for (JsonNode node : confidences) {
                String label = node.get("label").asText();
                double confidence = node.get("confidence").asDouble();
                allScores.add(new PredictionResponse.LabelScore(label, confidence));
            }
        }

        double topConfidence = allScores.isEmpty() ? 0.0
                : allScores.get(0).getConfidence();

        return new PredictionResponse(topLabel, topConfidence, allScores, statusText);
    }
}