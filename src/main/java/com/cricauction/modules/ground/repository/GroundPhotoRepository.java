package com.cricauction.modules.ground.repository;

import com.cricauction.modules.ground.entity.GroundPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroundPhotoRepository extends JpaRepository<GroundPhoto, Long> {
    List<GroundPhoto> findByGroundIdOrderByDisplayOrderAsc(Long groundId);
    void deleteByGroundId(Long groundId);
}
