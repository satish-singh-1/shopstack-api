package e_commerce.com.category;

import e_commerce.com.category.dto.CategoryRequest;
import e_commerce.com.category.dto.CategoryResponse;
import e_commerce.com.category.entity.Category;
import e_commerce.com.category.repository.CategoryRepository;
import e_commerce.com.category.service.CategoryServiceImpl;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService Unit Tests")
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    @DisplayName("createCategory() - should create active category")
    void createCategory_UniqueName_ReturnsCreated() {
        CategoryRequest req = new CategoryRequest();
        req.setName("Electronics");
        req.setDescription("Devices and gadgets");

        given(categoryRepository.existsByName("Electronics")).willReturn(false);
        given(categoryRepository.save(any(Category.class))).willAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CategoryResponse response = categoryService.createCategory(req);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Electronics");
        assertThat(response.getActive()).isTrue();
    }

    @Test
    @DisplayName("createCategory() - should reject duplicate category name")
    void createCategory_DuplicateName_ThrowsBadRequest() {
        CategoryRequest req = new CategoryRequest();
        req.setName("Electronics");

        given(categoryRepository.existsByName("Electronics")).willReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("updateCategory() & deleteCategory() - should update existing or throw 404 when missing")
    void updateAndDeleteCategory_Behavior() {
        Category existing = Category.builder().id(2L).name("Books").description("Old").active(true).build();
        CategoryRequest req = new CategoryRequest();
        req.setName("Audio");
        req.setDescription("Headphones");

        given(categoryRepository.findById(2L)).willReturn(Optional.of(existing));
        given(categoryRepository.save(existing)).willReturn(existing);

        CategoryResponse updated = categoryService.updateCategory(2L, req);
        assertThat(updated.getName()).isEqualTo("Audio");
        assertThat(updated.getDescription()).isEqualTo("Headphones");

        categoryService.deleteCategory(2L);
        then(categoryRepository).should().delete(existing);

        given(categoryRepository.findById(99L)).willReturn(Optional.empty());
        assertThatThrownBy(() -> categoryService.getCategoryById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getAllCategories() - should return all mapped categories")
    void getAllCategories_ReturnsList() {
        given(categoryRepository.findAll()).willReturn(List.of(
                Category.builder().id(1L).name("Tech").active(true).build()
        ));

        List<CategoryResponse> all = categoryService.getAllCategories();

        assertThat(all).hasSize(1);
        assertThat(all.get(0).getName()).isEqualTo("Tech");
    }
}
