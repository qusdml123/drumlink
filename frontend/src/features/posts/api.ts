import { fetchJson } from '../../shared/api/client';
import type { PostCategory } from '../../shared/types/domain';
import type { CommentResponse, PostPayload, PostResponse } from './types';

export type PostSearchFilters = {
  category: PostCategory | '';
  region: string;
};

export async function fetchPosts(filters: PostSearchFilters) {
  const params = new URLSearchParams();

  if (filters.category) {
    params.set('category', filters.category);
  }
  if (filters.region.trim()) {
    params.set('region', filters.region.trim());
  }

  const query = params.size > 0 ? `?${params.toString()}` : '';
  return fetchJson<PostResponse[]>(`/api/posts${query}`);
}

export async function createPost(payload: PostPayload) {
  return fetchJson<PostResponse>('/api/posts', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export async function fetchComments(postId: number) {
  return fetchJson<CommentResponse[]>(`/api/posts/${postId}/comments`);
}

export async function createComment(postId: number, content: string) {
  return fetchJson<CommentResponse>(`/api/posts/${postId}/comments`, {
    method: 'POST',
    body: JSON.stringify({ content }),
  });
}

export async function deleteComment(commentId: number) {
  return fetchJson<null>(`/api/comments/${commentId}`, { method: 'DELETE' });
}
