package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.entity.Consumption;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.repository.ConsumptionRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class StreakService {

    private final ConsumptionRepository consumptionRepository;
    private final UserRepository userRepository;

    public StreakService(ConsumptionRepository consumptionRepository, UserRepository userRepository) {
        this.consumptionRepository = consumptionRepository;
        this.userRepository = userRepository;
    }

    public User recalculateStreak(User user) {
        return recalculateStreak(user, LocalDate.now());
    }

    public User recalculateStreak(User user, LocalDate referenceDate) {
        List<Consumption> consumptions = consumptionRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        int dailyGoal = (user.getDailyWaterGoalMl() != null && user.getDailyWaterGoalMl() > 0)
                ? user.getDailyWaterGoalMl()
                : 2000;

        Map<LocalDate, Integer> dailyTotals = new HashMap<>();
        for (Consumption c : consumptions) {
            if (c.getCreatedAt() == null) continue;
            LocalDate date = c.getCreatedAt().toLocalDate();
            int scoredMl = c.getEffectiveHydrationMl() != null
                    ? c.getEffectiveHydrationMl()
                    : (c.getAmountMl() != null ? c.getAmountMl() : 0);
            dailyTotals.merge(date, scoredMl, Integer::sum);
        }

        TreeSet<LocalDate> qualifyingDates = new TreeSet<>();
        for (Map.Entry<LocalDate, Integer> entry : dailyTotals.entrySet()) {
            if (entry.getValue() >= dailyGoal) {
                qualifyingDates.add(entry.getKey());
            }
        }

        int longestStreak = 0;
        int currentRun = 0;
        LocalDate prevDate = null;
        for (LocalDate date : qualifyingDates) {
            if (prevDate != null && date.equals(prevDate.plusDays(1))) {
                currentRun++;
            } else {
                currentRun = 1;
            }
            if (currentRun > longestStreak) {
                longestStreak = currentRun;
            }
            prevDate = date;
        }

        int activeStreak = 0;
        LocalDate cursor = null;
        if (qualifyingDates.contains(referenceDate)) {
            cursor = referenceDate;
        } else if (qualifyingDates.contains(referenceDate.minusDays(1))) {
            cursor = referenceDate.minusDays(1);
        }

        while (cursor != null && qualifyingDates.contains(cursor)) {
            activeStreak++;
            cursor = cursor.minusDays(1);
        }

        user.setCurrentStreakDays(activeStreak);
        user.setLongestStreakDays(longestStreak);
        user.setLastGoalMetDate(qualifyingDates.isEmpty() ? null : qualifyingDates.last());

        return userRepository.save(user);
    }
}
