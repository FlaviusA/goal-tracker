package ro.uvt.goaltracker.time;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TimeEntryRepository extends JpaRepository<TimeEntry, Long> {

    List<TimeEntry> findByTaskIdOrderByStartedAtDesc(Long taskId);

    Optional<TimeEntry> findByTaskIdAndEndedAtIsNull(Long taskId);

    @Query("select e from TimeEntry e join fetch e.task where e.user.id = :userId and e.endedAt is null")
    Optional<TimeEntry> findRunningForUser(@Param("userId") Long userId);

    @Query("select e from TimeEntry e where e.task.id in :taskIds")
    List<TimeEntry> findByTaskIds(@Param("taskIds") Collection<Long> taskIds);

    @Query("select e from TimeEntry e where e.id = :id and e.user.id = :userId")
    Optional<TimeEntry> findOwned(@Param("id") Long id, @Param("userId") Long userId);

    /** Minutele lucrate (sesiuni încheiate), însumate pe obiectiv. */
    @Query("""
            select new ro.uvt.goaltracker.time.TimeEntryRepository$GoalMinutes(e.task.goal.id, sum(e.durationMinutes))
            from TimeEntry e
            where e.task.goal.id in :goalIds and e.endedAt is not null
            group by e.task.goal.id""")
    List<GoalMinutes> sumMinutesByGoalIds(@Param("goalIds") Collection<Long> goalIds);

    /** Sesiunile încheiate care au început în intervalul [from, to). */
    @Query("""
            select e from TimeEntry e
            where e.user.id = :userId and e.endedAt is not null
              and e.startedAt >= :from and e.startedAt < :to""")
    List<TimeEntry> findFinishedBetween(@Param("userId") Long userId,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    record GoalMinutes(Long goalId, Long minutes) {
    }
}
