package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.entity.Consumption;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.repository.ConsumptionRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreakServiceTest {

    @Mock
    private ConsumptionRepository consumptionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StreakService streakService;

    private Consumption entry(User user, int effectiveMl, LocalDate date) {
        Consumption c = new Consumption();
        c.setUser(user);
        c.setAmountMl(effectiveMl);
        c.setEffectiveHydrationMl(effectiveMl);
        c.setCreatedAt(LocalDateTime.of(date.getYear(), date.getMonth(), date.getDayOfMonth(), 12, 0));
        return c;
    }

    @Test
    void recalculateStreak_ThreeConsecutiveDaysEndingToday_ShouldReturnStreakOf3() {
        User user = new User("danila", "danila@vsfs.cz", 2000);
        user.setId(1L);
        LocalDate today = LocalDate.of(2026, 12, 12);

        List<Consumption> history = List.of(
                entry(user, 2000, today.minusDays(2)),
                entry(user, 1000, today.minusDays(1)),
                entry(user, 1200, today.minusDays(1)),
                entry(user, 2100, today)
        );

        when(consumptionRepository.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(history);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = streakService.recalculateStreak(user, today);

        assertEquals(3, updated.getCurrentStreakDays());
        assertEquals(3, updated.getLongestStreakDays());
        assertEquals(today, updated.getLastGoalMetDate());
    }

    @Test
    void recalculateStreak_MetYesterdayButNotYetToday_ShouldKeepActiveStreakAlive() {
        User user = new User("danila", "danila@vsfs.cz", 2000);
        user.setId(1L);
        LocalDate today = LocalDate.of(2026, 12, 12);

        List<Consumption> history = List.of(
                entry(user, 2000, today.minusDays(2)),
                entry(user, 2000, today.minusDays(1)),
                entry(user, 500, today) // still in progress today
        );

        when(consumptionRepository.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(history);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = streakService.recalculateStreak(user, today);

        assertEquals(2, updated.getCurrentStreakDays());
        assertEquals(2, updated.getLongestStreakDays());
        assertEquals(today.minusDays(1), updated.getLastGoalMetDate());
    }

    @Test
    void recalculateStreak_BrokenStreak_ShouldResetCurrentButKeepLongest() {
        User user = new User("danila", "danila@vsfs.cz", 2000);
        user.setId(1L);
        LocalDate today = LocalDate.of(2026, 12, 12);

        List<Consumption> history = List.of(
                entry(user, 2000, today.minusDays(6)),
                entry(user, 2000, today.minusDays(5)),
                entry(user, 2000, today.minusDays(4)),
                // missed days -3, -2, -1
                entry(user, 2000, today)
        );

        when(consumptionRepository.findByUserIdOrderByCreatedAtAsc(1L)).thenReturn(history);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = streakService.recalculateStreak(user, today);

        assertEquals(1, updated.getCurrentStreakDays());
        assertEquals(3, updated.getLongestStreakDays());
    }
}
