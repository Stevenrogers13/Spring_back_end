package com.dailycodework.dreamshops.service.product;

import com.dailycodework.dreamshops.dto.ProductDto;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.request.AddProductRequest;
import com.dailycodework.dreamshops.request.ProductUpdateRequest;

import java.util.List;

public interface IProductService {
    ProductDto addProduct(AddProductRequest request);

    ProductDto updateProduct(ProductUpdateRequest request, Long productId);

    void deleteProductById(Long id);

    ProductDto getProductDtoById(Long id);

    /** Internal helper for other services (cart, images) that need the entity itself. */
    Product getProductById(Long id);

    List<ProductDto> getAllProducts(int page, int size);

    List<ProductDto> getProductsByCategory(String category);

    List<ProductDto> getProductsByBrand(String brand);

    List<ProductDto> getProductsByCategoryAndBrand(String category, String brand);

    List<ProductDto> getProductsByName(String name);

    List<ProductDto> getProductsByBrandAndName(String brand, String name);

    Long countProductsByBrandAndName(String brand, String name);
}
