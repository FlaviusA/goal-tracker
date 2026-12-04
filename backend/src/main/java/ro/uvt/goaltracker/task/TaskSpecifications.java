package ro.uvt.goaltracker.task;

import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Locale;

/** Criterii de filtrare pentru GET /api/tasks, combinate dinamic. */
final class TaskSpecifications {

    private TaskSpecifications() {
    }

    static Specification<Task> ownedBy(Long userId) {
        return (root, q, cb) -> cb.equal(root.get("goal").get("user").get("id"), userId);
    }

    static Specification<Task> hasStatus(TaskStatus status) {
        return (root, q, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    static Specification<Task> hasPriority(TaskPriority priority) {
        return (root, q, cb) -> priority == null ? null : cb.equal(root.get("priority"), priority);
    }

    static Specification<Task> inGoal(Long goalId) {
        return (root, q, cb) -> goalId == null ? null : cb.equal(root.get("goal").get("id"), goalId);
    }

    static Specification<Task> dueFrom(LocalDate from) {
        return (root, q, cb) -> from == null ? null : cb.greaterThanOrEqualTo(root.get("dueDate"), from);
    }

    static Specification<Task> dueTo(LocalDate to) {
        return (root, q, cb) -> to == null ? null : cb.lessThanOrEqualTo(root.get("dueDate"), to);
    }

    static Specification<Task> overdue(Boolean overdue, LocalDate today) {
        return (root, q, cb) -> !Boolean.TRUE.equals(overdue) ? null : cb.and(
                cb.lessThan(root.get("dueDate"), today),
                cb.notEqual(root.get("status"), TaskStatus.DONE));
    }

    static Specification<Task> titleContains(String text) {
        return (root, q, cb) -> text == null || text.isBlank() ? null
                : cb.like(cb.lower(root.get("title")), "%" + text.trim().toLowerCase(Locale.ROOT) + "%");
    }
}
