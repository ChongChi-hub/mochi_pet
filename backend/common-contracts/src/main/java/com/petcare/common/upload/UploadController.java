package com.petcare.common.upload;

import com.petcare.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for issuing signed Cloudinary direct-upload parameters.
 */
@RestController
@RequestMapping("/api/v1/uploads")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class UploadController {

    private final CloudinarySignService cloudinarySignService;

    public UploadController(CloudinarySignService cloudinarySignService) {
        this.cloudinarySignService = cloudinarySignService;
    }

    @PostMapping("/sign")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UploadSignResponse>> signUpload(
            @Valid @RequestBody UploadSignRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(cloudinarySignService.sign(request)));
    }
}
