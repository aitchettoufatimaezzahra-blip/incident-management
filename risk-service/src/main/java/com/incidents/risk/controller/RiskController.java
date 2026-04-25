package com.incidents.risk.controller;

import com.incidents.risk.dto.RiskDto;
import com.incidents.risk.service.RiskAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
public class RiskController {

    private final RiskAnalysisService riskService;

    @PostMapping("/score")
    public ResponseEntity<RiskDto.ScoreResponse> calculateScore(@RequestBody RiskDto.ScoreRequest request) {
        return ResponseEntity.ok(riskService.calculateRiskScore(request));
    }

    @PostMapping("/similarity")
    public ResponseEntity<RiskDto.SimilarityResponse> findSimilar(@RequestBody RiskDto.SimilarityRequest request) {
        return ResponseEntity.ok(riskService.findSimilarIncident(request));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<RiskDto.DashboardResponse> dashboard() {
        return ResponseEntity.ok(riskService.getDashboard());
    }
}
