package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.AchievementProgressDto;
import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.exception.ResourceNotFoundException;
import cz.vsfs.danilalisitskii.beveragetracker.repository.AchievementRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.ConsumptionRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AchievementEvaluatorService {

    private final AchievementRepository achievementRepository;
    private final ConsumptionRepository consumptionRepository;
    private final UserRepository userRepository;

    public AchievementEvaluatorService(
            AchievementRepository achievementRepository,
            ConsumptionRepository consumptionRepository,
            UserRepository userRepository
    ) {
        this.achievementRepository = achievementRepository;
        this.consumptionRepository = consumptionRepository;
        this.userRepository = userRepository;
    }

    private record UserMetrics(
            long totalDrinks,
            long totalVolumeMl,
            long effectiveHydrationMl,
            int waterPercentage,
            int currentStreakDays
    ) {}

    public List<Achievement> evaluateForUser(User user) {
        List<Achievement> activeAchievements = achievementRepository.findAll().stream()
                .filter(Achievement::isRuleActive)
                .toList();

        if (activeAchievements.isEmpty()) {
            return List.of();
        }

        UserMetrics metrics = loadUserMetrics(user);
        List<Achievement> newlyUnlocked = new ArrayList<>();

        for (Achievement achievement : activeAchievements) {
            if (user.getAchievements().contains(achievement)) {
                continue;
            }
            Integer target = achievement.getEffectiveTargetValue();
            if (target == null || target < 1) {
                continue;
            }

            long currentValue = resolveMetricValue(metrics, achievement.getEffectiveRuleType());
            if (currentValue >= target) {
                user.getAchievements().add(achievement);
                newlyUnlocked.add(achievement);
            }
        }

        if (!newlyUnlocked.isEmpty()) {
            userRepository.save(user);
        }

        return newlyUnlocked;
    }

    public List<AchievementProgressDto> getUserAchievementProgress(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        UserMetrics metrics = loadUserMetrics(user);
        List<Achievement> allAchievements = achievementRepository.findAll();

        return allAchievements.stream()
                .filter(Achievement::isRuleActive)
                .map(achievement -> {
                    AchievementRuleType ruleType = achievement.getEffectiveRuleType();
                    int target = achievement.getEffectiveTargetValue() != null ? achievement.getEffectiveTargetValue() : 1;
                    long current = resolveMetricValue(metrics, ruleType);
                    boolean unlocked = user.getAchievements().contains(achievement);
                    int percent = unlocked
                            ? 100
                            : (int) Math.min(100, Math.round((current * 100.0) / Math.max(1, target)));

                    return new AchievementProgressDto(
                            achievement.getId(),
                            achievement.getName(),
                            achievement.getDescription(),
                            achievement.getPoints(),
                            ruleType,
                            target,
                            current,
                            percent,
                            unlocked,
                            achievement.isRuleActive()
                    );
                })
                .toList();
    }

    private UserMetrics loadUserMetrics(User user) {
        Long userId = user.getId();
        long totalDrinks = safeLong(consumptionRepository.countByUserId(userId));
        long totalVolume = safeLong(consumptionRepository.sumTotalVolumeByUserId(userId));
        long effectiveHydration = safeLong(consumptionRepository.sumEffectiveHydrationByUserId(userId));
        long pureWaterVolume = safeLong(consumptionRepository.sumPureWaterVolumeByUserId(userId));
        int waterPct = totalVolume > 0 ? (int) Math.round((pureWaterVolume * 100.0) / totalVolume) : 0;
        int currentStreak = user.getCurrentStreakDays() != null ? user.getCurrentStreakDays() : 0;

        return new UserMetrics(totalDrinks, totalVolume, effectiveHydration, waterPct, currentStreak);
    }

    private long resolveMetricValue(UserMetrics metrics, AchievementRuleType ruleType) {
        return switch (ruleType) {
            case TOTAL_DRINKS -> metrics.totalDrinks();
            case TOTAL_VOLUME_ML -> metrics.totalVolumeMl();
            case EFFECTIVE_HYDRATION_ML -> metrics.effectiveHydrationMl();
            case DAILY_STREAK -> metrics.currentStreakDays();
            case WATER_PERCENTAGE -> metrics.totalDrinks() > 0 ? metrics.waterPercentage() : 0;
        };
    }

    private long safeLong(Long value) {
        return value != null ? value : 0L;
    }
}
