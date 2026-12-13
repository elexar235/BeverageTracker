package cz.vsfs.danilalisitskii.beveragetracker.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "achievements")
public class Achievement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    @NotBlank(message = "Name is necessary.")
    private String name;

    private String description;

    private Integer points;

    @Column(name = "required_consumptions")
    private Integer requiredConsumptions;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type")
    private AchievementRuleType ruleType = AchievementRuleType.TOTAL_DRINKS;

    @Column(name = "target_value")
    @Min(value = 1, message = "Target value must be at least 1.")
    private Integer targetValue;

    @Column(name = "active")
    private Boolean active = true;

    public Achievement(String name, String description, Integer points) {
        this.name = name;
        this.description = description;
        this.points = points;
        this.ruleType = AchievementRuleType.TOTAL_DRINKS;
        this.active = true;
    }

    public Achievement(String name, String description, Integer points, AchievementRuleType ruleType, Integer targetValue) {
        this.name = name;
        this.description = description;
        this.points = points;
        this.ruleType = ruleType != null ? ruleType : AchievementRuleType.TOTAL_DRINKS;
        this.targetValue = targetValue;
        this.requiredConsumptions = (this.ruleType == AchievementRuleType.TOTAL_DRINKS) ? targetValue : null;
        this.active = true;
    }

    public Integer getEffectiveTargetValue() {
        if (targetValue != null) {
            return targetValue;
        }
        return requiredConsumptions;
    }

    public AchievementRuleType getEffectiveRuleType() {
        return ruleType != null ? ruleType : AchievementRuleType.TOTAL_DRINKS;
    }

    public boolean isRuleActive() {
        return active == null || active;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Achievement other = (Achievement) obj;
        if (id != null && other.id != null) {
            return Objects.equals(id, other.id);
        }
        return Objects.equals(name, other.name);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
