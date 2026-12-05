package com.finledger.category;


import com.finledger.exception.DuplicateResourceException;
import com.finledger.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void create_shouldReturnCreatedCategory_whenNameDoesNotExist() {

        CategoryRequest request = new CategoryRequest("Test name", CategoryType.EXPENSE);

        when(categoryRepository.existsByNameIgnoreCase(request.name())).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CategoryResponse response = categoryService.create(request);

        assertThat(response.name()).isEqualTo(request.name());
        assertThat(response.type()).isEqualTo(request.type());
    }

    @Test
    void create_shouldThrowDuplicateResourceException_whenNameAlreadyExists() {

        CategoryRequest request = new CategoryRequest("Test name", CategoryType.EXPENSE);

        when(categoryRepository.existsByNameIgnoreCase(request.name())).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request)).isInstanceOf(DuplicateResourceException.class);
        verify(categoryRepository, never()).save(any());
    }


    @Test
    void findById_shouldThrowResourceNotFoundException_whenCategoryNotFound() {

        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(10L)).isInstanceOf(ResourceNotFoundException.class);
    }

}
