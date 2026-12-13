package cz.vsfs.danilalisitskii.beveragetracker.controller.dto;

import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AchievementCreateDto {
    @NotBlank(message = "Name is necessary.")
    private String name;

    @NotBlank(message = "Description is necessary.")
    private String description;

    @NotNull(message = "Points are necessary.")
    @Min(value = 1, message = "Points must be at least 1.")
    private Integer points;

    // Optional legacy field kept for backward compatibility
    private Integer requiredConsumptions;

    private AchievementRuleType ruleType = AchievementRuleType.TOTAL_DRINKS;

    @Min(value = 1, message = "Target value must be at least 1.")
    private Integer targetValue;

    private Boolean active = true;

    public Integer resolveTargetValue() {
        return targetValue != null ? targetValue : requiredConsumptions;
    }
}
