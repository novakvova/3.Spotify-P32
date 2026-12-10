package org.example.repositories;

import org.example.entities.Song;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ISongRepository extends JpaRepository<Song, Long> {
    Page<Song> findAll(Pageable pageable);
    Optional<Song> findByNameAndAlbumId(String name, Long albumId);
    List<Song> findByNameContainingIgnoreCase(String name);
    Page<Song> findByNameContainingIgnoreCase(String name, Pageable pageable);
    List<Song> findByAlbumId(Long albumId);

    @Query(
            value = "SELECT DISTINCT s FROM Song s JOIN s.genres g WHERE g.id = :genreId",
            countQuery = "SELECT COUNT(DISTINCT s.id) FROM Song s JOIN s.genres g WHERE g.id = :genreId"
    )
    Page<Song> findByGenreId(@Param("genreId") Long genreId, Pageable pageable);

    @Query(
            value = "SELECT DISTINCT s FROM Song s JOIN s.genres g WHERE g.id = :genreId AND LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))",
            countQuery = "SELECT COUNT(DISTINCT s.id) FROM Song s JOIN s.genres g WHERE g.id = :genreId AND LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))"
    )
    Page<Song> findByGenreIdAndName(@Param("genreId") Long genreId, @Param("name") String name, Pageable pageable);

    @Modifying
    @Query("UPDATE Song s SET s.playCount = COALESCE(s.playCount, 0) + 1 WHERE s.id = :songId")
    void incrementPlayCount(@Param("songId") Long songId);
}