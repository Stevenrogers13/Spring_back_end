package com.dailycodework.dreamshops.service.product;

import com.dailycodework.dreamshops.dto.ImageDto;
import com.dailycodework.dreamshops.dto.ProductDto;
import com.dailycodework.dreamshops.exceptions.ProductNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Category;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.repository.ImageRepository;
import com.dailycodework.dreamshops.repository.ProductRepository;
import com.dailycodework.dreamshops.request.AddProductRequest;
import com.dailycodework.dreamshops.request.ProductUpdateRequest;
import com.dailycodework.dreamshops.service.category.ICategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService implements IProductService {
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;
    private final ImageRepository imageRepository;
    private final ICategoryService categoryService;
    private final EntityMapper mapper;

    @Override
    @Transactional
    public ProductDto addProduct(AddProductRequest request) {
        // Use the existing category if there is one, otherwise create it.
        Category category = categoryService.findOrCreate(request.category().name());
        Product product = new Product(
                request.name().trim(),
                request.brand().trim(),
                request.price(),
                request.inventory(),
                request.description(),
                category);
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductDto updateProduct(ProductUpdateRequest request, Long productId) {
        Product product = getProductById(productId);
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setPrice(request.price());
        product.setInventory(request.inventory());
        product.setDescription(request.description());
        product.setCategory(categoryService.findOrCreate(request.category().name()));
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProductById(Long id) {
        // Products that appear in past orders are protected by a foreign key -> 409.
        productRepository.delete(getProductById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto getProductDtoById(Long id) {
        return toDto(getProductById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found!"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getAllProducts(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        List<Product> products = productRepository
                .findAll(PageRequest.of(safePage, safeSize, Sort.by("id")))
                .getContent();
        return toDtos(products);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getProductsByCategory(String category) {
        return toDtos(productRepository.findByCategoryNameIgnoreCase(category.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getProductsByBrand(String brand) {
        return toDtos(productRepository.findByBrandIgnoreCase(brand.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getProductsByCategoryAndBrand(String category, String brand) {
        return toDtos(productRepository.findByCategoryNameIgnoreCaseAndBrandIgnoreCase(category.trim(), brand.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getProductsByName(String name) {
        return toDtos(productRepository.findByNameIgnoreCase(name.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> getProductsByBrandAndName(String brand, String name) {
        return toDtos(productRepository.findByBrandIgnoreCaseAndNameIgnoreCase(brand.trim(), name.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public Long countProductsByBrandAndName(String brand, String name) {
        return productRepository.countByBrandIgnoreCaseAndNameIgnoreCase(brand.trim(), name.trim());
    }

    private ProductDto toDto(Product product) {
        return toDtos(List.of(product)).get(0);
    }

    /** Builds DTOs for many products with ONE image query (no N+1) and without loading image bytes. */
    private List<ProductDto> toDtos(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<Long, List<ImageDto>> imagesByProduct = imageRepository.findSummariesByProductIds(ids).stream()
                .collect(Collectors.groupingBy(
                        ImageRepository.ImageSummary::getProductId,
                        Collectors.mapping(image -> mapper.toImageDto(image.getId(), image.getFileName()), Collectors.toList())));
        return products.stream()
                .map(product -> mapper.toProductDto(
                        product, imagesByProduct.getOrDefault(product.getId(), Collections.emptyList())))
                .toList();
    }
}
