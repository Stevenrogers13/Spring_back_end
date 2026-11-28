package com.dailycodework.dreamshops.service.category;

import com.dailycodework.dreamshops.dto.CategoryDto;
import com.dailycodework.dreamshops.model.Category;
import com.dailycodework.dreamshops.request.CategoryRequest;

import java.util.List;

public interface ICategoryService {
    CategoryDto getCategoryById(Long id);

    CategoryDto getCategoryByName(String name);

    List<CategoryDto> getAllCategories();

    CategoryDto addCategory(CategoryRequest request);

    CategoryDto updateCategory(CategoryRequest request, Long id);

    void deleteCategoryById(Long id);

    /** Internal helper for other services: returns the existing category or creates it. */
    Category findOrCreate(String name);
}
