package com.shopsphere.service;

import com.shopsphere.dto.ProductDtos.*;
import com.shopsphere.entity.Category;
import com.shopsphere.entity.Inventory;
import com.shopsphere.entity.Product;
import com.shopsphere.entity.ProductImage;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.CategoryRepository;
import com.shopsphere.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final AuditService auditService;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository, AuditService auditService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.auditService = auditService;
    }

    public Page<ProductResponse> getProducts(String keyword, Long categoryId, String brand,
                                             BigDecimal minPrice, BigDecimal maxPrice,
                                             int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String cleanBrand = (brand != null && !brand.isBlank()) ? brand.trim() : null;
        return productRepository.searchProducts(cleanKeyword, categoryId, cleanBrand, minPrice, maxPrice, pageable)
                .map(this::toResponse);
    }

    @Cacheable(value = "productDetails", key = "#id")
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return toResponse(product);
    }

    public List<ProductResponse> getRecommendedProducts(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return productRepository.findTop4ByCategoryIdAndIdNotAndActiveTrue(product.getCategory().getId(), productId)
                .stream().map(this::toResponse).toList();
    }

    @Cacheable("categories")
    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(c -> new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription()))
                .toList();
    }

    @CacheEvict(value = "categories", allEntries = true)
    public CategoryDto createCategory(CategoryDto dto, String adminEmail) {
        if (categoryRepository.findByNameIgnoreCase(dto.getName()).isPresent()) {
            throw new BadRequestException("Category already exists: " + dto.getName());
        }
        Category cat = new Category();
        cat.setName(dto.getName().trim());
        cat.setSlug(toSlug(dto.getName()));
        cat.setDescription(dto.getDescription());
        Category saved = categoryRepository.save(cat);
        auditService.record(adminEmail, "CREATE_CATEGORY", "CATEGORY", saved.getId().toString(), saved.getName());
        return new CategoryDto(saved.getId(), saved.getName(), saved.getSlug(), saved.getDescription());
    }

    @Transactional
    @CacheEvict(value = "productDetails", allEntries = true)
    public ProductResponse createProduct(ProductRequest req, String adminEmail) {
        if (productRepository.existsBySku(req.getSku())) {
            throw new BadRequestException("SKU already exists: " + req.getSku());
        }
        Category category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Product product = new Product();
        product.setName(req.getName().trim());
        product.setSlug(toSlug(req.getName()) + "-" + UUID.randomUUID().toString().substring(0, 6));
        product.setDescription(req.getDescription());
        product.setBrand(req.getBrand().trim());
        product.setPrice(req.getPrice());
        product.setDiscountPrice(req.getDiscountPrice());
        product.setSku(req.getSku().trim());
        product.setCategory(category);

        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setStockQuantity(req.getStockQuantity());
        inventory.setLowStockThreshold(req.getLowStockThreshold());
        product.setInventory(inventory);

        if (req.getImageUrls() != null) {
            for (int i = 0; i < req.getImageUrls().size(); i++) {
                String url = req.getImageUrls().get(i);
                if (url != null && !url.isBlank()) {
                    product.getImages().add(new ProductImage(product, url.trim(), i == 0));
                }
            }
        }

        Product saved = productRepository.save(product);
        auditService.record(adminEmail, "CREATE_PRODUCT", "PRODUCT", saved.getId().toString(), saved.getName());
        return toResponse(saved);
    }

    @Transactional
    @CacheEvict(value = "productDetails", key = "#id")
    public ProductResponse updateProduct(Long id, ProductRequest req, String adminEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        Category category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        String newSku = req.getSku().trim();
        if (!product.getSku().equalsIgnoreCase(newSku) && productRepository.existsBySku(newSku)) {
            throw new BadRequestException("SKU already exists: " + newSku);
        }

        product.setName(req.getName().trim());
        product.setDescription(req.getDescription());
        product.setBrand(req.getBrand().trim());
        product.setPrice(req.getPrice());
        product.setDiscountPrice(req.getDiscountPrice());
        product.setSku(newSku);
        product.setCategory(category);

        if (product.getInventory() != null) {
            product.getInventory().setStockQuantity(req.getStockQuantity());
            product.getInventory().setLowStockThreshold(req.getLowStockThreshold());
        }

        if (req.getImageUrls() != null) {
            product.getImages().clear();
            for (int i = 0; i < req.getImageUrls().size(); i++) {
                String url = req.getImageUrls().get(i);
                if (url != null && !url.isBlank()) {
                    product.getImages().add(new ProductImage(product, url.trim(), i == 0));
                }
            }
        }

        Product saved = productRepository.save(product);
        auditService.record(adminEmail, "UPDATE_PRODUCT", "PRODUCT", saved.getId().toString(), saved.getName());
        return toResponse(saved);
    }

    @Transactional
    @CacheEvict(value = "productDetails", key = "#id")
    public void deleteProduct(Long id, String adminEmail) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        product.setActive(false);
        productRepository.save(product);
        auditService.record(adminEmail, "DEACTIVATE_PRODUCT", "PRODUCT", id.toString(), product.getName());
    }

    public ProductResponse toResponse(Product p) {
        ProductResponse dto = new ProductResponse();
        dto.setId(p.getId());
        dto.setName(p.getName());
        dto.setSlug(p.getSlug());
        dto.setDescription(p.getDescription());
        dto.setBrand(p.getBrand());
        dto.setPrice(p.getPrice());
        dto.setDiscountPrice(p.getDiscountPrice());
        dto.setEffectivePrice(p.getEffectivePrice());
        dto.setSku(p.getSku());
        dto.setCategoryId(p.getCategory().getId());
        dto.setCategoryName(p.getCategory().getName());
        dto.setStockQuantity(p.getInventory() != null ? p.getInventory().getStockQuantity() : 0);
        dto.setLowStockThreshold(p.getInventory() != null ? p.getInventory().getLowStockThreshold() : 5);
        dto.setAverageRating(p.getAverageRating());
        dto.setReviewCount(p.getReviewCount());
        dto.setActive(p.isActive());
        dto.setImages(p.getImages().stream().map(ProductImage::getImageUrl).toList());
        return dto;
    }

    private String toSlug(String input) {
        return input.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
