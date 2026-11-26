package com.rentvideo.service;

import com.rentvideo.dto.VideoRequest;
import com.rentvideo.dto.VideoResponse;
import com.rentvideo.entity.Video;
import com.rentvideo.exception.ResourceNotFoundException;
import com.rentvideo.repository.VideoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VideoService {

    private final VideoRepository videoRepository;

    public VideoService(VideoRepository videoRepository) {
        this.videoRepository = videoRepository;
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> listAvailable(String genre) {
        List<Video> videos = (genre == null || genre.isBlank())
                ? videoRepository.findByAvailableTrue()
                : videoRepository.findByAvailableTrueAndGenreIgnoreCase(genre.trim());
        return videos.stream().map(VideoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VideoResponse getAvailableById(Long id) {
        return videoRepository.findByIdAndAvailableTrue(id)
                .map(VideoResponse::from)
                .orElseThrow(() -> notFound(id));
    }

    @Transactional
    public VideoResponse create(VideoRequest req) {
        Video v = new Video();
        apply(v, req);
        v.setAvailable(req.available() == null || req.available()); // default: available
        return VideoResponse.from(videoRepository.save(v));
    }

    @Transactional
    public VideoResponse update(Long id, VideoRequest req) {
        Video v = videoRepository.findById(id).orElseThrow(() -> notFound(id));
        apply(v, req);
        if (req.available() != null) {
            v.setAvailable(req.available());
        }
        return VideoResponse.from(videoRepository.save(v));
    }

    @Transactional
    public void delete(Long id) {
        if (!videoRepository.existsById(id)) {
            throw notFound(id);
        }
        videoRepository.deleteById(id);
    }

    private void apply(Video v, VideoRequest req) {
        v.setTitle(req.title().trim());
        v.setDirector(req.director().trim());
        v.setGenre(req.genre().trim());
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Video not found with id: " + id);
    }
}
