package in.tdb.support.category;

import in.tdb.support.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categories.existsByName(name)) {
            throw nameTaken(name);
        }
        return CategoryResponse.from(categories.save(new Category(name, request.activeOrDefault())));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = find(id);
        String name = request.name().trim();
        if (categories.existsByNameAndIdNot(name, id)) {
            throw nameTaken(name);
        }
        category.update(name, request.activeOrDefault());
        return CategoryResponse.from(category);
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long id) {
        return CategoryResponse.from(find(id));
    }

    private Category find(Long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.notFound("Category", id));
    }

    private static ApiException nameTaken(String name) {
        return ApiException.conflict("CATEGORY_NAME_TAKEN", "A category named '" + name + "' already exists");
    }
}
