package com.drumlink.infra.persistence.post;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.drumlink.domain.post.Post;
import com.drumlink.domain.post.PostCategory;
import com.drumlink.domain.post.PostRepository;

@Repository
public class PostRepositoryAdapter implements PostRepository {

    private final PostJpaRepository postJpaRepository;

    public PostRepositoryAdapter(PostJpaRepository postJpaRepository) {
        this.postJpaRepository = postJpaRepository;
    }

    @Override
    public Post save(Post post) {
        return postJpaRepository.save(post);
    }

    @Override
    public Optional<Post> findById(Long id) {
        return postJpaRepository.findById(id);
    }

    @Override
    public List<Post> findAll() {
        return postJpaRepository.findAll();
    }

    @Override
    public List<Post> findByCategory(PostCategory category) {
        return postJpaRepository.findByCategory(category);
    }

    @Override
    public List<Post> search(PostCategory category, String region) {
        return postJpaRepository.search(category, region);
    }

    @Override
    public void delete(Post post) {
        postJpaRepository.delete(post);
    }
}
