package in.tdb.support.ticket;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class TicketSearchQuery {

    private final EntityManager entityManager;

    TicketSearchQuery(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    List<Ticket> findPagePlusOne(TicketSearch search) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Ticket> query = cb.createQuery(Ticket.class);
        Root<Ticket> ticket = query.from(Ticket.class);
        Path<Integer> rank = ticket.get("priorityRank");
        Path<Instant> createdAt = ticket.get("createdAt");
        Path<Long> id = ticket.get("id");

        List<Predicate> where = new ArrayList<>();
        if (search.status() != null) {
            where.add(cb.equal(ticket.get("status"), search.status()));
        }
        if (search.priority() != null) {
            where.add(cb.equal(rank, search.priority().rank()));
        }
        if (search.categoryId() != null) {
            where.add(cb.equal(ticket.get("category").get("id"), search.categoryId()));
        }
        if (search.assignedAgentId() != null) {
            where.add(cb.equal(ticket.get("assignedAgentId"), search.assignedAgentId()));
        }
        if (search.employeeEmail() != null) {
            where.add(cb.equal(ticket.get("employeeEmail"), search.employeeEmail()));
        }
        if (search.after() != null) {
            where.add(afterCursor(cb, rank, createdAt, id, search.after()));
        }

        query.select(ticket)
                .where(where.toArray(Predicate[]::new))
                .orderBy(cb.desc(rank), cb.asc(createdAt), cb.asc(id));
        return entityManager.createQuery(query).setMaxResults(search.size() + 1).getResultList();
    }

    private static Predicate afterCursor(CriteriaBuilder cb, Path<Integer> rank, Path<Instant> createdAt,
                                         Path<Long> id, TicketCursor after) {
        Predicate lowerPriority = cb.lessThan(rank, after.priorityRank());
        Predicate samePriorityLater = cb.and(cb.equal(rank, after.priorityRank()),
                cb.or(cb.greaterThan(createdAt, after.createdAt()),
                        cb.and(cb.equal(createdAt, after.createdAt()), cb.greaterThan(id, after.id()))));
        return cb.or(lowerPriority, samePriorityLater);
    }
}
