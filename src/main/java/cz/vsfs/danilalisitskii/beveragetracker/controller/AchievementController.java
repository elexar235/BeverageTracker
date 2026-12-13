package cz.vsfs.danilalisitskii.beveragetracker.controller;

import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementCreateDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementProgressDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.mappers.AchievementMapper;
import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import cz.vsfs.danilalisitskii.beveragetracker.service.AchievementEvaluatorService;
import cz.vsfs.danilalisitskii.beveragetracker.service.AchievementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/achievements")
public class AchievementController {

    private final AchievementService achievementService;
    private final AchievementMapper achievementMapper;
    private final AchievementEvaluatorService achievementEvaluatorService;

    public AchievementController(
            AchievementService achievementService,
            AchievementMapper achievementMapper,
            AchievementEvaluatorService achievementEvaluatorService
    ) {
        this.achievementService = achievementService;
        this.achievementMapper = achievementMapper;
        this.achievementEvaluatorService = achievementEvaluatorService;
    }

    @GetMapping
    public List<AchievementDto> findAll() {
        return achievementService.findAll().stream()
                .map(achievementMapper::toDto)
                .toList();
    }

    @GetMapping("/rule-types")
    public List<AchievementRuleType> getRuleTypes() {
        return Arrays.asList(AchievementRuleType.values());
    }

    @GetMapping("/progress/{userId}")
    public List<AchievementProgressDto> getUserProgress(@PathVariable Long userId) {
        return achievementEvaluatorService.getUserAchievementProgress(userId);
    }

    @GetMapping("/{id}")
    public AchievementDto findById(@PathVariable Long id) {
        Achievement achievement = achievementService.findById(id);
        return achievementMapper.toDto(achievement);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AchievementDto create(@RequestBody @Valid AchievementCreateDto createDto) {
        Achievement achievement = achievementMapper.toEntity(createDto);
        Achievement createdAchievement = achievementService.create(achievement);
        return achievementMapper.toDto(createdAchievement);
    }

    @PutMapping("/{id}")
    public AchievementDto update(@PathVariable Long id, @RequestBody @Valid AchievementCreateDto createDto) {
        Achievement achievementDetails = achievementMapper.toEntity(createDto);
        Achievement updatedAchievement = achievementService.update(id, achievementDetails);
        return achievementMapper.toDto(updatedAchievement);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        achievementService.delete(id);
    }
}
