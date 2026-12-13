package cz.vsfs.danilalisitskii.beveragetracker.controller.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class UserDto {
    private Long id;
    private String username;
    private String email;
    private Integer dailyWaterGoalMl;
    private String role;
    private Integer currentStreakDays;
    private Integer longestStreakDays;

    private List<String> achievements; // just strings instead of Achievement objects to avoid stackoverflow

    public UserDto(Long id, String username, String email, List<String> achievements) {
        this(id, username, email, 2000, "ROLE_USER", 0, 0, achievements);
    }

    public UserDto(Long id, String username, String email, Integer dailyWaterGoalMl, List<String> achievements) {
        this(id, username, email, dailyWaterGoalMl, "ROLE_USER", 0, 0, achievements);
    }

    public UserDto(Long id, String username, String email, Integer dailyWaterGoalMl, String role, List<String> achievements) {
        this(id, username, email, dailyWaterGoalMl, role, 0, 0, achievements);
    }

    public UserDto(
            Long id,
            String username,
            String email,
            Integer dailyWaterGoalMl,
            String role,
            Integer currentStreakDays,
            Integer longestStreakDays,
            List<String> achievements
    ) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.dailyWaterGoalMl = dailyWaterGoalMl;
        this.role = role;
        this.currentStreakDays = currentStreakDays != null ? currentStreakDays : 0;
        this.longestStreakDays = longestStreakDays != null ? longestStreakDays : 0;
        this.achievements = achievements;
    }
}
