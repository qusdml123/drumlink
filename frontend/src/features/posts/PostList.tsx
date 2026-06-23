import type { AuthState } from '../auth/types';
import { AppLink } from '../../shared/router/AppLink';
import { formatDateTime } from '../../shared/utils/date';
import {
  labelForAvailableDay,
  labelForGenre,
  labelForPostCategory,
  labelForRecruitmentStatus,
} from '../../shared/utils/labels';
import { PostComments } from './PostComments';
import type { PostListState } from './types';

export function PostList({ auth, postState }: { auth: AuthState; postState: PostListState }) {
  if (postState.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        게시글을 불러오는 중
      </div>
    );
  }

  if (postState.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>게시글 조회 실패</strong>
        <span>{postState.message}</span>
      </div>
    );
  }

  if (postState.posts.length === 0) {
    return (
      <div className="result result-muted">
        <strong>게시글 없음</strong>
        <span>조건에 맞는 게시글이 아직 없습니다.</span>
      </div>
    );
  }

  return (
    <div className="post-list">
      {postState.posts.map((post) => (
        <article className="post-item" key={post.id}>
          <div className="post-meta">
            <span>{labelForPostCategory(post.category)}</span>
            {post.region ? <span>{post.region}</span> : null}
            <span>조회 {post.viewCount}</span>
          </div>
          <h2>{post.title}</h2>
          <p>{post.content}</p>
          {post.performance ? (
            <dl className="post-detail">
              <div>
                <dt>공연 일시</dt>
                <dd>{formatDateTime(post.performance.performanceDate)}</dd>
              </div>
              <div>
                <dt>장소</dt>
                <dd>{post.performance.venue}</dd>
              </div>
              {post.performance.ticketPrice !== null ? (
                <div>
                  <dt>티켓</dt>
                  <dd>{post.performance.ticketPrice.toLocaleString()}원</dd>
                </div>
              ) : null}
            </dl>
          ) : null}
          {post.recruit ? (
            <>
              <dl className="post-detail">
                <div>
                  <dt>밴드</dt>
                  <dd>{post.recruit.bandName}</dd>
                </div>
                <div>
                  <dt>장르</dt>
                  <dd>{labelForGenre(post.recruit.genre)}</dd>
                </div>
                <div>
                  <dt>합주</dt>
                  <dd>{labelForAvailableDay(post.recruit.practiceDay)}</dd>
                </div>
                <div>
                  <dt>상태</dt>
                  <dd>{labelForRecruitmentStatus(post.recruit.recruitmentStatus)}</dd>
                </div>
              </dl>
              <div className="post-actions">
                <AppLink className="secondary-action" href={`/recruits/${post.id}/matches`}>
                  추천 드러머 보기
                </AppLink>
              </div>
            </>
          ) : null}
          <PostComments auth={auth} postId={post.id} />
        </article>
      ))}
    </div>
  );
}
