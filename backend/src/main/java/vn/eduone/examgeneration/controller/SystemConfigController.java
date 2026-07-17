package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.eduone.examgeneration.dto.systemconfig.SystemConfigResponseDTO;
import vn.eduone.examgeneration.dto.systemconfig.UpdateSystemConfigRequestDTO;
import vn.eduone.examgeneration.service.SystemConfigService;

@RestController
@RequestMapping("/api/v1/system-config")
@RequiredArgsConstructor
public class SystemConfigController {

    private final SystemConfigService systemConfigService;

    @GetMapping
    public ResponseEntity<SystemConfigResponseDTO> getSystemConfig() {
        return ResponseEntity.ok(systemConfigService.getSystemConfig());
    }

    @PutMapping
    public ResponseEntity<SystemConfigResponseDTO> updateSystemConfig(@RequestBody UpdateSystemConfigRequestDTO request) {
        return ResponseEntity.ok(systemConfigService.updateSystemConfig(request));
    }
}
