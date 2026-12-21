package in.tdb.support.ticket;

import in.tdb.support.category.Category;
import in.tdb.support.category.CategoryRepository;
import in.tdb.support.common.ApiException;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepository tickets;
    private final TicketSearchQuery searchQuery;
    private final CategoryRepository categories;
    private final Clock clock;
    private final ZoneId businessZone;

    public TicketService(TicketRepository tickets, TicketSearchQuery searchQuery, CategoryRepository categories,
                         Clock clock, ZoneId businessZone) {
        this.tickets = tickets;
        this.searchQuery = searchQuery;
        this.categories = categories;
        this.clock = clock;
        this.businessZone = businessZone;
    }

    @Transactional
    public TicketResponse create(CreateTicketRequest request) {
        Category category = activeCategory(request.categoryId());
        Ticket ticket = new Ticket(request.employeeName().trim(), request.employeeEmail(), category,
                request.subject().trim(), request.description().trim(), request.priority(), clock.instant());
        return TicketResponse.from(tickets.save(ticket), businessZone);
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id) {
        Ticket ticket = tickets.findById(id).orElseThrow(() -> ApiException.notFound("Ticket", id));
        return TicketResponse.from(ticket, businessZone);
    }

    @Transactional(readOnly = true)
    public TicketPage search(TicketSearch search) {
        List<Ticket> found = searchQuery.findPagePlusOne(search);
        boolean hasMore = found.size() > search.size();
        List<Ticket> page = hasMore ? found.subList(0, search.size()) : found;
        String nextCursor = hasMore ? TicketCursor.of(page.get(page.size() - 1)).encode() : null;
        return new TicketPage(page.stream().map(t -> TicketSummary.from(t, businessZone)).toList(), nextCursor);
    }

    private Category activeCategory(Long categoryId) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> ApiException.unprocessable("CATEGORY_NOT_FOUND",
                        "Category " + categoryId + " does not exist"));
        if (!category.isActive()) {
            throw ApiException.unprocessable("CATEGORY_INACTIVE",
                    "Category " + categoryId + " is inactive and does not accept new tickets");
        }
        return category;
    }
}
