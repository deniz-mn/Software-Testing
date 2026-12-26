package com.example.screenlog.repository;

import com.example.screenlog.domain.model.MediaTitle;

import java.util.List;
import java.util.Optional;

public interface MediaTitleRepository {
    List<MediaTitle> findAll();
    Optional<MediaTitle> findById(String id);
}
