package com.streamguard.api;

import com.streamguard.dto.RuleDto;
import com.streamguard.rules.RuleModel;
import com.streamguard.rules.RuleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<RuleModel> list() {
        return ruleService.allRules();
    }

    @PostMapping
    public ResponseEntity<RuleModel> create(@Valid @RequestBody RuleDto dto) {
        return ResponseEntity.ok(ruleService.create(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RuleModel> update(@PathVariable("id") UUID id, @Valid @RequestBody RuleDto dto) {
        Optional<RuleModel> updated = ruleService.update(id, dto);
        return updated.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") UUID id) {
        boolean deleted = ruleService.delete(id);
        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
