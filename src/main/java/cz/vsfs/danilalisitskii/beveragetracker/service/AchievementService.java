package cz.vsfs.danilalisitskii.beveragetracker.service;

import cz.vsfs.danilalisitskii.beveragetracker.entity.Achievement;
import cz.vsfs.danilalisitskii.beveragetracker.entity.AchievementRuleType;
import cz.vsfs.danilalisitskii.beveragetracker.entity.User;
import cz.vsfs.danilalisitskii.beveragetracker.repository.AchievementRepository;
import cz.vsfs.danilalisitskii.beveragetracker.exception.ResourceNotFoundException;
import cz.vsfs.danilalisitskii.beveragetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AchievementService {
    private final AchievementRepository achievementRepository;
    private final UserRepository userRepository;

    public AchievementService(AchievementRepository achievementRepository, UserRepository userRepository) {
        this.achievementRepository = achievementRepository;
        this.userRepository = userRepository;
    }

    public List<Achievement> findAll() {
        return achievementRepository.findAll();
    }

    public Achievement create(Achievement achievement) {
        if (achievementRepository.existsByName(achievement.getName())) {
            throw new IllegalArgumentException("Achievement with name '" + achievement.getName() + "' already exists");
        }
        normalizeRuleFields(achievement);
        return achievementRepository.save(achievement);
    }

    public Achievement findById(Long id) {
        return achievementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Achievement not found with id: " + id));
    }

    public Achievement update(Long id, Achievement achievementDetails) {
        Achievement achievement = findById(id);

        achievement.setName(achievementDetails.getName());
        achievement.setDescription(achievementDetails.getDescription());
        achievement.setPoints(achievementDetails.getPoints());
        achievement.setRuleType(achievementDetails.getEffectiveRuleType());
        achievement.setTargetValue(achievementDetails.getEffectiveTargetValue());
        achievement.setActive(achievementDetails.isRuleActive());
        normalizeRuleFields(achievement);

        return achievementRepository.save(achievement);
    }

    public Achievement toggleActive(Long id) {
        Achievement achievement = findById(id);
        achievement.setActive(!achievement.isRuleActive());
        return achievementRepository.save(achievement);
    }

    @Transactional
    public void delete(Long id) {
        Achievement achievement = findById(id);

        // Remove this achievement from all users who have it
        List<User> users = userRepository.findAllByAchievementsContains(achievement);
        for (User user : users) {
            user.getAchievements().remove(achievement);
            userRepository.save(user);
        }

        achievementRepository.delete(achievement);
    }

    private void normalizeRuleFields(Achievement achievement) {
        if (achievement.getRuleType() == null) {
            achievement.setRuleType(AchievementRuleType.TOTAL_DRINKS);
        }
        if (achievement.getTargetValue() == null && achievement.getRequiredConsumptions() != null) {
            achievement.setTargetValue(achievement.getRequiredConsumptions());
        }
        if (achievement.getRuleType() == AchievementRuleType.TOTAL_DRINKS) {
            achievement.setRequiredConsumptions(achievement.getTargetValue());
        } else {
            achievement.setRequiredConsumptions(null);
        }
        if (achievement.getActive() == null) {
            achievement.setActive(true);
        }
    }
}
