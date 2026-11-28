package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.dto.CategoryDto;
import com.dailycodework.dreamshops.request.CategoryRequest;
import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.service.category.ICategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("${api.prefix}/categories")
public class CategoryController {
    private final ICategoryService categoryService;

    @GetMapping("/all")
    public ResponseEntity<ApiResponse> getAllCategories() {
        List<CategoryDto> categories = categoryService.getAllCategories();
        return ResponseEntity.ok(new ApiResponse("Found!", categories));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/add")
    public ResponseEntity<ApiResponse> addCategory(@Valid @RequestBody CategoryRequest request) {
        CategoryDto category = categoryService.addCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Success", category));
    }

    @GetMapping("/category/{id}/category")
    public ResponseEntity<ApiResponse> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse("Found", categoryService.getCategoryById(id)));
    }

    // Distinct path from the by-id route: two handlers with the same URL pattern make Spring fail at startup.
    @GetMapping("/category/{name}/by-name")
    public ResponseEntity<ApiResponse> getCategoryByName(@PathVariable @NotBlank @Size(max = 100) String name) {
        return ResponseEntity.ok(new ApiResponse("Found", categoryService.getCategoryByName(name)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/category/{id}/delete")
    public ResponseEntity<ApiResponse> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategoryById(id);
        return ResponseEntity.ok(new ApiResponse("Delete success", null));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/category/{id}/update")
    public ResponseEntity<ApiResponse> updateCategory(@PathVariable Long id,
                                                      @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(new ApiResponse("Update success!", categoryService.updateCategory(request, id)));
    }
}
