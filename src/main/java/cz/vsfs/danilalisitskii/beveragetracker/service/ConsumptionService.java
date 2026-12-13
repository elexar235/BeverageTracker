package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.entity.BeverageType;
import cz.vsfs.danilalisitskii.beveragetracker.entity.Consumption;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.repository.ConsumptionRepository;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import cz.vsfs.danilalisitskii.beveragetracker.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ConsumptionService {
    private final ConsumptionRepository consumptionRepository;
    private final UserRepository userRepository;
    private final BeverageTypeService beverageTypeService;
    private final StreakService streakService;
    private final AchievementEvaluatorService achievementEvaluatorService;

    public ConsumptionService(
            ConsumptionRepository consumptionRepository,
            UserRepository userRepository,
            BeverageTypeService beverageTypeService,
            StreakService streakService,
            AchievementEvaluatorService achievementEvaluatorService
    ) {
        this.consumptionRepository = consumptionRepository;
        this.userRepository = userRepository;
        this.beverageTypeService = beverageTypeService;
        this.streakService = streakService;
        this.achievementEvaluatorService = achievementEvaluatorService;
    }

    @Transactional
    public Consumption addConsumption(Long userId, Integer amountMl) {
        return addConsumption(userId, amountMl, null);
    }

    @Transactional
    public Consumption addConsumption(Long userId, Integer amountMl, Long beverageTypeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BeverageType beverageType = (beverageTypeId != null)
                ? beverageTypeService.findById(beverageTypeId)
                : beverageTypeService.getOrDefaultWater();

        int effectiveHydrationMl = (int) Math.round(amountMl * beverageType.getHydrationFactor());

        Consumption consumption = new Consumption();
        consumption.setUser(user);
        consumption.setBeverageType(beverageType);
        consumption.setAmountMl(amountMl);
        consumption.setEffectiveHydrationMl(effectiveHydrationMl);
        consumption.setCreatedAt(LocalDateTime.now());
        consumption = consumptionRepository.save(consumption);

        streakService.recalculateStreak(user);
        achievementEvaluatorService.evaluateForUser(user);

        return consumption;
    }

    @Transactional
    public void deleteConsumption(Long id) {
        Consumption consumption = consumptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consumption not found with id: " + id));
        User user = consumption.getUser();
        consumptionRepository.delete(consumption);
        if (user != null) {
            streakService.recalculateStreak(user);
        }
    }

    public java.util.List<Consumption> findAll() {
        return consumptionRepository.findAll();
    }

    public java.util.List<cz.vsfs.danilalisitskii.beveragetracker.controller.dto.UserStatsDto> getTopDrinkers() {
        return consumptionRepository.findTopDrinkers();
    }
}
