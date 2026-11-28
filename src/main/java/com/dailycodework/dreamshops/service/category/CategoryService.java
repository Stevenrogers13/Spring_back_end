package com.dailycodework.dreamshops.service.category;

import com.dailycodework.dreamshops.dto.CategoryDto;
import com.dailycodework.dreamshops.exceptions.AlreadyExistsException;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Category;
import com.dailycodework.dreamshops.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService implements ICategoryService {
    private final CategoryRepository categoryRepository;
    private final EntityMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public CategoryDto getCategoryById(Long id) {
        return mapper.toCategoryDto(findById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDto getCategoryByName(String name) {
        return categoryRepository.findByNameIgnoreCase(name.trim())
                .map(mapper::toCategoryDto)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found!"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream().map(mapper::toCategoryDto).toList();
    }

    @Override
    @Transactional
    public CategoryDto addCategory(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new AlreadyExistsException(name + " already exists");
        }
        return mapper.toCategoryDto(categoryRepository.save(new Category(name)));
    }

    @Override
    @Transactional
    public CategoryDto updateCategory(CategoryRequest request, Long id) {
        Category category = findById(id);
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new AlreadyExistsException(name + " already exists");
                });
        category.setName(name);
        return mapper.toCategoryDto(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategoryById(Long id) {
        // A category that still has products is rejected by the database (foreign key) -> 409.
        categoryRepository.delete(findById(id));
    }

    @Override
    @Transactional
    public Category findOrCreate(String name) {
        String trimmed = name.trim();
        return categoryRepository.findByNameIgnoreCase(trimmed)
                .orElseGet(() -> categoryRepository.save(new Category(trimmed)));
    }

    private Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found!"));
    }
}
