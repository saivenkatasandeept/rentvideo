package com.rentvideo.controller;

import com.rentvideo.dto.VideoRequest;
import com.rentvideo.dto.VideoResponse;
import com.rentvideo.service.VideoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    /** CUSTOMER or ADMIN: list available videos (optional ?genre= filter). */
    @GetMapping
    public List<VideoResponse> list(@RequestParam(required = false) String genre) {
        return videoService.listAvailable(genre);
    }

    /** CUSTOMER or ADMIN: get one available video. */
    @GetMapping("/{id}")
    public VideoResponse get(@PathVariable Long id) {
        return videoService.getAvailableById(id);
    }

    /** ADMIN only. */
    @PostMapping
    public ResponseEntity<VideoResponse> create(@Valid @RequestBody VideoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(videoService.create(request));
    }

    /** ADMIN only. */
    @PutMapping("/{id}")
    public VideoResponse update(@PathVariable Long id, @Valid @RequestBody VideoRequest request) {
        return videoService.update(id, request);
    }

    /** ADMIN only. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        videoService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
