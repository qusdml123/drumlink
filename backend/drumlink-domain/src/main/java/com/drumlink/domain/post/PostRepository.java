package com.drumlink.domain.post;

import java.util.List;
import java.util.Optional;

public interface PostRepository {

    Post save(Post post);

    Optional<Post> findById(Long id);

    List<Post> findAll();

    List<Post> findByCategory(PostCategory category);

    List<Post> search(PostCategory category, String region);

    void delete(Post post);
}
