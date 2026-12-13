package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.repository.AchievementRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.ConsumptionRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementEvaluatorServiceTest {

    @Mock
    private AchievementRepository achievementRepository;

    @Mock
    private ConsumptionRepository consumptionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AchievementEvaluatorService evaluatorService;

    @Test
    void evaluateForUser_ShouldUnlockAllMatchingActiveRulesAndSkipInactiveOrUnmet() {
        User user = new User("danila", "danila@vsfs.cz", 2000);
        user.setId(1L);
        user.setCurrentStreakDays(3);

        Achievement drinksRule = new Achievement("5 Drinks", "Log 5 drinks", 20, AchievementRuleType.TOTAL_DRINKS, 5);
        drinksRule.setId(1L);

        Achievement volumeRule = new Achievement("3L Raw", "Drink 3000 ml", 30, AchievementRuleType.TOTAL_VOLUME_ML, 3000);
        volumeRule.setId(2L);

        Achievement scoredRule = new Achievement("5L Scored", "Reach 5000 ml scored", 50, AchievementRuleType.EFFECTIVE_HYDRATION_ML, 5000);
        scoredRule.setId(3L);

        Achievement streakRule = new Achievement("3-Day Streak", "3 days in a row", 100, AchievementRuleType.DAILY_STREAK, 3);
        streakRule.setId(4L);

        Achievement waterPctRule = new Achievement("Pure Water 80%", "80% water", 60, AchievementRuleType.WATER_PERCENTAGE, 80);
        waterPctRule.setId(5L);

        Achievement inactiveRule = new Achievement("Paused Rule", "Disabled by admin", 99, AchievementRuleType.TOTAL_DRINKS, 1);
        inactiveRule.setId(6L);
        inactiveRule.setActive(false);

        when(achievementRepository.findAll()).thenReturn(List.of(
                drinksRule, volumeRule, scoredRule, streakRule, waterPctRule, inactiveRule
        ));
        when(consumptionRepository.countByUserId(1L)).thenReturn(6L);
        when(consumptionRepository.sumTotalVolumeByUserId(1L)).thenReturn(3500L);
        when(consumptionRepository.sumEffectiveHydrationByUserId(1L)).thenReturn(3200L); // below 5000 -> unmet
        when(consumptionRepository.sumPureWaterVolumeByUserId(1L)).thenReturn(3000L);     // 3000/3500 = 86% -> met
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Achievement> unlocked = evaluatorService.evaluateForUser(user);

        assertEquals(4, unlocked.size());
        assertTrue(unlocked.contains(drinksRule));
        assertTrue(unlocked.contains(volumeRule));
        assertTrue(unlocked.contains(streakRule));
        assertTrue(unlocked.contains(waterPctRule));
        assertFalse(unlocked.contains(scoredRule));
        assertFalse(unlocked.contains(inactiveRule));
        verify(userRepository).save(user);
    }
}
