package ro.uvt.goaltracker.task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    @Query("select t from Task t join fetch t.goal g where t.id = :id and g.user.id = :userId")
    Optional<Task> findOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Query("select t from Task t join fetch t.goal where t.goal.id = :goalId order by t.createdAt")
    List<Task> findByGoalId(@Param("goalId") Long goalId);

    /** Numărul total de task-uri și numărul celor finalizate, pe obiectiv. */
    @Query("""
            select new ro.uvt.goaltracker.task.TaskRepository$GoalTaskCounts(
                t.goal.id, count(t),
                sum(case when t.status = ro.uvt.goaltracker.task.TaskStatus.DONE then 1L else 0L end))
            from Task t
            where t.goal.id in :goalIds
            group by t.goal.id""")
    List<GoalTaskCounts> countByGoalIds(@Param("goalIds") List<Long> goalIds);

    @Query("""
            select t from Task t join fetch t.goal g
            where g.user.id = :userId and t.status = ro.uvt.goaltracker.task.TaskStatus.DONE
              and t.completedAt >= :from and t.completedAt < :to""")
    List<Task> findCompletedBetween(@Param("userId") Long userId,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    record GoalTaskCounts(Long goalId, Long total, Long done) {
    }
}
