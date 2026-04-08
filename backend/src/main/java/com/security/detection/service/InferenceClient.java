package com.security.detection.service;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.util.List;

@Service
public class InferenceClient {

    @Value("${app.inference-url}")
    private String inferenceUrl;

    private final RestTemplate restTemplate;

    public InferenceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Data
    public static class DetectionBox {
        private String label;     // 模型输出标签
        private Double score;     // 置信度
        private Integer xmin;
        private Integer ymin;
        private Integer xmax;
        private Integer ymax;
    }

    @Data
    public static class PredictResponse {
        private String model;
        private Integer width;
        private Integer height;
        private List<DetectionBox> detections;
    }

    public PredictResponse predict(File imageFile, String modelPath, Double threshold) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(imageFile));
        body.add("model_path", modelPath == null ? "" : modelPath);
        body.add("threshold", threshold == null ? "" : String.valueOf(threshold));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<PredictResponse> resp = restTemplate.exchange(
                inferenceUrl, HttpMethod.POST, entity, PredictResponse.class);

        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            throw new IllegalStateException("推理服务返回异常: " + resp.getStatusCode());
        }
        return resp.getBody();
    }
}
