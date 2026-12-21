package in.tdb.support.category;

public record CategoryResponse(Long id, String name, boolean active) {

    static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.isActive());
    }
}
