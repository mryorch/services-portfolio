package com.portfolio.photo.web;

import com.portfolio.photo.dto.PhotoResponse;
import com.portfolio.photo.dto.PhotoUrlResponse;
import com.portfolio.photo.service.PhotoService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/photos")
@Validated
public class PhotoController {

    private final PhotoService service;

    public PhotoController(PhotoService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse upload(@AuthenticationPrincipal Jwt jwt,
                                @RequestParam("file") MultipartFile file,
                                @RequestParam @NotBlank @Size(max = 150) String title,
                                @RequestParam(required = false) @Size(max = 1000) String description) {
        return service.upload(jwt.getSubject(), file, title, description);
    }

    @GetMapping
    public Page<PhotoResponse> list(@AuthenticationPrincipal Jwt jwt,
                                    @PageableDefault(size = 20, sort = "uploadedAt", direction = Sort.Direction.DESC)
                                    Pageable pageable) {
        return service.list(jwt.getSubject(), pageable);
    }

    @GetMapping("/{id}")
    public PhotoResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.get(jwt.getSubject(), id);
    }

    /** URL temporal firmada para descargar/ver la imagen directamente desde S3. */
    @GetMapping("/{id}/url")
    public PhotoUrlResponse url(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.presignedUrl(jwt.getSubject(), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }
}
