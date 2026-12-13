package cz.vsfs.danilalisitskii.beveragetracker.repository;

import cz.vsfs.danilalisitskii.beveragetracker.entity.Consumption;
import cz.vsfs.danilalisitskii.beveragetracker.controller.dto.UserStatsDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsumptionRepository extends JpaRepository<Consumption, Long> {
    Long countByUserId(Long userId);

    List<Consumption> findByUserIdOrderByCreatedAtAsc(Long userId);

    @Query("SELECT COALESCE(SUM(c.amountMl), 0) FROM Consumption c WHERE c.user.id = :userId")
    Long sumTotalVolumeByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(COALESCE(c.effectiveHydrationMl, c.amountMl)), 0) FROM Consumption c WHERE c.user.id = :userId")
    Long sumEffectiveHydrationByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(c.amountMl), 0) FROM Consumption c JOIN c.beverageType bt WHERE c.user.id = :userId AND bt.hydrationFactor >= 1.0")
    Long sumPureWaterVolumeByUserId(@Param("userId") Long userId);

    @Query("SELECT new cz.vsfs.danilalisitskii.beveragetracker.controller.dto.UserStatsDto(u.username, SUM(c.amountMl)) " +
            "FROM Consumption c JOIN c.user u " +
            "GROUP BY u.username " +
            "ORDER BY SUM(c.amountMl) DESC")
    List<UserStatsDto> findTopDrinkers();
}
