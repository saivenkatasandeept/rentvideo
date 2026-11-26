package com.rentvideo.repository;

import com.rentvideo.entity.Video;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VideoRepository extends JpaRepository<Video, Long> {
    List<Video> findByAvailableTrue();

    List<Video> findByAvailableTrueAndGenreIgnoreCase(String genre);

    Optional<Video> findByIdAndAvailableTrue(Long id);
}
