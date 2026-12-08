
package com.ecam.clickup.controllers;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MultipartFile;

import com.ecam.clickup.models.Image;
import com.ecam.clickup.services.ImageService;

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

    @GetMapping("/{ideeId}")
    public ResponseEntity<byte[]> getImage(@PathVariable Long ideeId)
            throws IOException {

        byte[] image = imageService.recupererImage(ideeId);

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.IMAGE_JPEG)
                .body(image);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> gererErreurImage(RuntimeException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}
