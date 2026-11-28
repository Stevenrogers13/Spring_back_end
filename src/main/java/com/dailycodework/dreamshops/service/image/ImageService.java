package com.dailycodework.dreamshops.service.image;

import com.dailycodework.dreamshops.dto.ImageDto;
import com.dailycodework.dreamshops.exceptions.InvalidRequestException;
import com.dailycodework.dreamshops.exceptions.ResourceNotFoundException;
import com.dailycodework.dreamshops.mapper.EntityMapper;
import com.dailycodework.dreamshops.model.Image;
import com.dailycodework.dreamshops.model.Product;
import com.dailycodework.dreamshops.repository.ImageRepository;
import com.dailycodework.dreamshops.service.product.IProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ImageService implements IImageService {
    private static final int MAX_FILES_PER_UPLOAD = 10;
    private static final int MAX_IMAGES_PER_PRODUCT = 10;
    private static final int MAX_FILE_NAME_LENGTH = 100;

    private final ImageRepository imageRepository;
    private final IProductService productService;
    private final EntityMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Image getImageById(Long id) {
        return imageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No image found with id: " + id));
    }

    @Override
    @Transactional
    public void deleteImageById(Long id) {
        imageRepository.delete(getImageById(id));
    }

    @Override
    @Transactional
    public List<ImageDto> saveImages(Long productId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new InvalidRequestException("At least one file is required");
        }
        if (files.size() > MAX_FILES_PER_UPLOAD) {
            throw new InvalidRequestException("At most " + MAX_FILES_PER_UPLOAD + " files can be uploaded at once");
        }
        Product product = productService.getProductById(productId);
        if (imageRepository.countByProductId(productId) + files.size() > MAX_IMAGES_PER_PRODUCT) {
            throw new InvalidRequestException("A product can have at most " + MAX_IMAGES_PER_PRODUCT + " images");
        }

        List<ImageDto> saved = new ArrayList<>();
        for (MultipartFile file : files) {
            Image image = new Image();
            image.setProduct(product);
            applyFile(image, file);
            Image savedImage = imageRepository.save(image);
            saved.add(mapper.toImageDto(savedImage.getId(), savedImage.getFileName()));
        }
        return saved;
    }

    @Override
    @Transactional
    public ImageDto updateImage(MultipartFile file, Long imageId) {
        Image image = getImageById(imageId);
        applyFile(image, file);
        Image savedImage = imageRepository.save(image);
        return mapper.toImageDto(savedImage.getId(), savedImage.getFileName());
    }

    private void applyFile(Image image, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException("Uploaded file is empty");
        }
        try {
            byte[] bytes = file.getBytes();
            // The stored type comes from the file's real content, not from client-supplied headers.
            String detectedType = ImageTypeDetector.detect(bytes)
                    .orElseThrow(() -> new InvalidRequestException("Only JPEG, PNG, GIF and WebP images are allowed"));
            image.setData(bytes);
            image.setFileType(detectedType);
            image.setFileName(sanitizeFileName(file.getOriginalFilename()));
        } catch (IOException e) {
            throw new InvalidRequestException("Could not read the uploaded file");
        }
    }

    /** Keeps only a safe set of characters so the name is harmless in headers and file systems. */
    static String sanitizeFileName(String original) {
        if (original == null || original.isBlank()) {
            return "image";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (name.length() > MAX_FILE_NAME_LENGTH) {
            name = name.substring(name.length() - MAX_FILE_NAME_LENGTH);
        }
        return name.isBlank() ? "image" : name;
    }
}
