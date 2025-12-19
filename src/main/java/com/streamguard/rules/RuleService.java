package com.streamguard.rules;

import com.streamguard.dto.RuleDto;
import com.streamguard.persistence.RuleEntity;
import com.streamguard.persistence.RuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RuleService {

    private final RuleRepository repository;
    private volatile List<RuleModel> cachedRules = List.of();

    public RuleService(RuleRepository repository) {
        this.repository = repository;
        reloadCache();
    }

    public List<RuleModel> allRules() {
        return cachedRules;
    }

    public Optional<RuleModel> getRule(UUID id) {
        return cachedRules.stream().filter(r -> r.id().equals(id)).findFirst();
    }

    @Transactional
    public RuleModel create(RuleDto dto) {
        RuleEntity entity = new RuleEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(dto.name());
        entity.setEnabled(dto.enabled());
        entity.setConditions(dto.when());
        entity.setActions(dto.actions());
        repository.save(entity);
        reloadCache();
        return toModel(entity);
    }

    @Transactional
    public Optional<RuleModel> update(UUID id, RuleDto dto) {
        Optional<RuleEntity> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        RuleEntity entity = existing.get();
        entity.setName(dto.name());
        entity.setEnabled(dto.enabled());
        entity.setConditions(dto.when());
        entity.setActions(dto.actions());
        repository.save(entity);
        reloadCache();
        return Optional.of(toModel(entity));
    }

    @Transactional
    public boolean delete(UUID id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        reloadCache();
        return true;
    }

    private RuleModel toModel(RuleEntity entity) {
        return new RuleModel(entity.getId(), entity.getName(), entity.isEnabled(), entity.getConditions(), entity.getActions());
    }

    private void reloadCache() {
        cachedRules = repository.findAll().stream().map(this::toModel).collect(Collectors.toList());
    }
}
