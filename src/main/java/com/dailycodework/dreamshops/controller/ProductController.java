package com.dailycodework.dreamshops.controller;

import com.dailycodework.dreamshops.dto.ProductDto;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.request.AddProductRequest;
import com.dailycodework.dreamshops.request.ProductUpdateRequest;
import com.dailycodework.dreamshops.response.ApiResponse;
import com.dailycodework.dreamshops.service.product.IProductService;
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
@RequestMapping("${api.prefix}/products")
public class ProductController {
    private final IProductService productService;

    /** Paged so the catalog can grow without ever returning an unbounded list (size is capped at 100). */
    @GetMapping("/all")
    public ResponseEntity<ApiResponse> getAllProducts(@RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(new ApiResponse("success", productService.getAllProducts(page, size)));
    }

    @GetMapping("/product/{productId}/product")
    public ResponseEntity<ApiResponse> getProductById(@PathVariable Long productId) {
        return ResponseEntity.ok(new ApiResponse("success", productService.getProductDtoById(productId)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/add")
    public ResponseEntity<ApiResponse> addProduct(@Valid @RequestBody AddProductRequest request) {
        ProductDto product = productService.addProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse("Add product success!", product));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/product/{productId}/update")
    public ResponseEntity<ApiResponse> updateProduct(@Valid @RequestBody ProductUpdateRequest request,
                                                     @PathVariable Long productId) {
        return ResponseEntity.ok(new ApiResponse("Update product success!", productService.updateProduct(request, productId)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/product/{productId}/delete")
    public ResponseEntity<ApiResponse> deleteProduct(@PathVariable Long productId) {
        productService.deleteProductById(productId);
        return ResponseEntity.ok(new ApiResponse("Delete product success!", productId));
    }

    @GetMapping("/products/by/brand-and-name")
    public ResponseEntity<ApiResponse> getProductByBrandAndName(
            @RequestParam @NotBlank @Size(max = 100) String brandName,
            @RequestParam @NotBlank @Size(max = 200) String productName) {
        return found(productService.getProductsByBrandAndName(brandName, productName));
    }

    @GetMapping("/products/by/category-and-brand")
    public ResponseEntity<ApiResponse> getProductByCategoryAndBrand(
            @RequestParam @NotBlank @Size(max = 100) String category,
            @RequestParam @NotBlank @Size(max = 100) String brand) {
        return found(productService.getProductsByCategoryAndBrand(category, brand));
    }

    @GetMapping("/products/{name}/products")
    public ResponseEntity<ApiResponse> getProductByName(@PathVariable @NotBlank @Size(max = 200) String name) {
        return found(productService.getProductsByName(name));
    }

    @GetMapping("/product/by-brand")
    public ResponseEntity<ApiResponse> findProductByBrand(@RequestParam @NotBlank @Size(max = 100) String brand) {
        return found(productService.getProductsByBrand(brand));
    }

    @GetMapping("/product/{category}/all/products")
    public ResponseEntity<ApiResponse> findProductByCategory(@PathVariable @NotBlank @Size(max = 100) String category) {
        return found(productService.getProductsByCategory(category));
    }

    @GetMapping("/product/count/by-brand/and-name")
    public ResponseEntity<ApiResponse> countProductsByBrandAndName(
            @RequestParam @NotBlank @Size(max = 100) String brand,
            @RequestParam @NotBlank @Size(max = 200) String name) {
        return ResponseEntity.ok(new ApiResponse("Product count!", productService.countProductsByBrandAndName(brand, name)));
    }

    private ResponseEntity<ApiResponse> found(List<ProductDto> products) {
        if (products.isEmpty()) {
            throw new ResourceNotFoundException("No products found");
        }
        return ResponseEntity.ok(new ApiResponse("success", products));
    }
}
