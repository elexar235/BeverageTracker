package cz.vsfs.danilalisitskii.beveragetracker.controller;

import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementCreateDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.mappers.AchievementMapper;
import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.service.AchievementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/achievements")
public class AdminAchievementController {

    private final AchievementService achievementService;
    private final AchievementMapper achievementMapper;

    public AdminAchievementController(AchievementService achievementService, AchievementMapper achievementMapper) {
        this.achievementService = achievementService;
        this.achievementMapper = achievementMapper;
    }

    @GetMapping
    public List<AchievementDto> findAllRules() {
        return achievementService.findAll().stream()
                .map(achievementMapper::toDto)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AchievementDto createRule(@RequestBody @Valid AchievementCreateDto createDto) {
        Achievement achievement = achievementMapper.toEntity(createDto);
        Achievement saved = achievementService.create(achievement);
        return achievementMapper.toDto(saved);
    }

    @PutMapping("/{id}")
    public AchievementDto updateRule(@PathVariable Long id, @RequestBody @Valid AchievementCreateDto createDto) {
        Achievement details = achievementMapper.toEntity(createDto);
        Achievement updated = achievementService.update(id, details);
        return achievementMapper.toDto(updated);
    }

    @PatchMapping("/{id}/toggle")
    public AchievementDto toggleRule(@PathVariable Long id) {
        Achievement updated = achievementService.toggleActive(id);
        return achievementMapper.toDto(updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable Long id) {
        achievementService.delete(id);
    }
}
