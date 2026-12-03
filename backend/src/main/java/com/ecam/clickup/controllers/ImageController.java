
package com.ecam.clickup.controllers;

import com.ecam.clickup.models.Image;
import com.ecam.clickup.services.ImageService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Image> uploadImage(
            @RequestParam("file") MultipartFile fichier,
            @RequestParam("ideeId") Long ideeId) throws IOException {

        Image image = imageService.sauvegarderImage(fichier, ideeId);

        return ResponseEntity.ok(image);
    }
}
