package cz.vsfs.danilalisitskii.beveragetracker.controller.dto.mappers;

import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementCreateDto;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementDto;
import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import org.springframework.stereotype.Component;

@Component
public class AchievementMapper {

    public AchievementDto toDto(Achievement achievement) {
        if (achievement == null) return null;
        return new AchievementDto(
                achievement.getId(),
                achievement.getName(),
                achievement.getDescription(),
                achievement.getPoints(),
                achievement.getRequiredConsumptions(),
                achievement.getEffectiveRuleType(),
                achievement.getEffectiveTargetValue(),
                achievement.isRuleActive()
        );
    }

    public Achievement toEntity(AchievementCreateDto dto) {
        AchievementRuleType ruleType = dto.getRuleType() != null
                ? dto.getRuleType()
                : AchievementRuleType.TOTAL_DRINKS;
        Integer resolvedTarget = dto.resolveTargetValue();
        if (resolvedTarget == null || resolvedTarget < 1) {
            throw new IllegalArgumentException("Target value (targetValue or requiredConsumptions) must be at least 1");
        }
        if (ruleType == AchievementRuleType.WATER_PERCENTAGE && resolvedTarget > 100) {
            throw new IllegalArgumentException("WATER_PERCENTAGE target value cannot exceed 100");
        }

        Achievement achievement = new Achievement(
                dto.getName(),
                dto.getDescription(),
                dto.getPoints(),
                ruleType,
                resolvedTarget
        );
        achievement.setActive(dto.getActive() != null ? dto.getActive() : true);
        return achievement;
    }
}
