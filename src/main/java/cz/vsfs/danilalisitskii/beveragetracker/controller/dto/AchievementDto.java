package cz.vsfs.danilalisitskii.beveragetracker.controller.dto;

import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AchievementDto {
    private Long id;
    private String name;
    private String description;
    private Integer points;
    private Integer requiredConsumptions;
    private AchievementRuleType ruleType;
    private Integer targetValue;
    private Boolean active;
}
