import { type FormEvent, useEffect, useState } from 'react';

import type { AuthState } from '../auth/types';
import { fetchJson, formatApiError } from '../../shared/api/client';
import { postCategories } from '../../shared/constants/options';
import type { PostCategory } from '../../shared/types/domain';
import type { SaveState } from '../../shared/types/ui';
import { PostCreateForm } from './PostCreateForm';
import { PostList } from './PostList';
import type { PostListState, PostPayload, PostResponse } from './types';

export function PostsPage({ auth }: { auth: AuthState }) {
  const [postState, setPostState] = useState<PostListState>({ status: 'loading' });
  const [categoryFilter, setCategoryFilter] = useState<PostCategory | ''>('');
  const [regionFilter, setRegionFilter] = useState('');
  const [saveState, setSaveState] = useState<SaveState>({ status: 'idle' });

  useEffect(() => {
    void loadPosts();
  }, []);

  async function loadPosts(filters = { category: categoryFilter, region: regionFilter }) {
    setPostState({ status: 'loading' });

    try {
      const params = new URLSearchParams();
      if (filters.category) {
        params.set('category', filters.category);
      }
      if (filters.region.trim()) {
        params.set('region', filters.region.trim());
      }

      const query = params.size > 0 ? `?${params.toString()}` : '';
      const response = await fetchJson<PostResponse[]>(`/api/posts${query}`);
      setPostState({ status: 'loaded', posts: response.data ?? [] });
    } catch (error) {
      setPostState({
        status: 'error',
        message: error instanceof Error ? error.message : '게시글을 불러오지 못했습니다.',
      });
    }
  }

  async function createPost(payload: PostPayload) {
    setSaveState({ status: 'saving' });

    try {
      await fetchJson<PostResponse>('/api/posts', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      setSaveState({ status: 'success', message: '게시글을 등록했습니다.' });
      await loadPosts();
    } catch (error) {
      setSaveState({ status: 'error', message: formatApiError(error) });
    }
  }

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void loadPosts({ category: categoryFilter, region: regionFilter });
  }

  return (
    <section className="content-panel" aria-labelledby="posts-title">
      <p className="eyebrow">Community</p>
      <h1 id="posts-title">게시글</h1>
      <p className="summary">
        공연 홍보, 드러머 PR, 멤버 모집글을 한 화면에서 확인합니다. 목록은 공개이고,
        글 작성은 카카오 로그인 후 가능합니다.
      </p>

      <form className="filter-bar" onSubmit={submitSearch}>
        <label>
          <span>카테고리</span>
          <select
            value={categoryFilter}
            onChange={(event) => setCategoryFilter(event.target.value as PostCategory | '')}
          >
            <option value="">전체</option>
            {postCategories.map((category) => (
              <option key={category.value} value={category.value}>
                {category.label}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span>지역</span>
          <input
            placeholder="예: 서울"
            value={regionFilter}
            onChange={(event) => setRegionFilter(event.target.value)}
          />
        </label>
        <button className="secondary-action" type="submit">
          검색
        </button>
      </form>

      {auth.status === 'authenticated' ? (
        <PostCreateForm isSaving={saveState.status === 'saving'} onSubmit={createPost} />
      ) : (
        <div className="result result-muted">
          <strong>글 작성은 로그인 필요</strong>
          <span>목록은 볼 수 있고, 새 게시글 등록은 카카오 로그인 후 가능합니다.</span>
        </div>
      )}

      {saveState.status === 'success' ? (
        <div className="result result-success">
          <strong>저장 완료</strong>
          <span>{saveState.message}</span>
        </div>
      ) : null}

      {saveState.status === 'error' ? (
        <div className="result result-error" role="alert">
          <strong>저장 실패</strong>
          <span>{saveState.message}</span>
        </div>
      ) : null}

      <PostList auth={auth} postState={postState} />
    </section>
  );
}
