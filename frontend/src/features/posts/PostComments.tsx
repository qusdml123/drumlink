import { type FormEvent, useEffect, useState } from 'react';

import type { AuthState } from '../auth/types';
import { fetchJson, formatApiError } from '../../shared/api/client';
import type { SaveState } from '../../shared/types/ui';
import { formatDateTime } from '../../shared/utils/date';
import type { CommentListState, CommentResponse } from './types';

export function PostComments({ auth, postId }: { auth: AuthState; postId: number }) {
  const [commentState, setCommentState] = useState<CommentListState>({ status: 'loading' });
  const [content, setContent] = useState('');
  const [saveState, setSaveState] = useState<SaveState>({ status: 'idle' });

  useEffect(() => {
    let ignore = false;

    async function loadComments() {
      setCommentState({ status: 'loading' });

      try {
        const response = await fetchJson<CommentResponse[]>(`/api/posts/${postId}/comments`);

        if (!ignore) {
          setCommentState({ status: 'loaded', comments: response.data ?? [] });
        }
      } catch (error) {
        if (!ignore) {
          setCommentState({
            status: 'error',
            message: error instanceof Error ? error.message : '댓글을 불러오지 못했습니다.',
          });
        }
      }
    }

    void loadComments();

    return () => {
      ignore = true;
    };
  }, [postId]);

  async function submitComment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedContent = content.trim();

    if (!trimmedContent) {
      return;
    }

    setSaveState({ status: 'saving' });

    try {
      const response = await fetchJson<CommentResponse>(`/api/posts/${postId}/comments`, {
        method: 'POST',
        body: JSON.stringify({ content: trimmedContent }),
      });

      setContent('');
      setSaveState({ status: 'success', message: '댓글을 등록했습니다.' });

      const createdComment = response.data;

      if (createdComment) {
        setCommentState((current) =>
          current.status === 'loaded'
            ? { status: 'loaded', comments: [...current.comments, createdComment] }
            : { status: 'loaded', comments: [createdComment] },
        );
      }
    } catch (error) {
      setSaveState({ status: 'error', message: formatApiError(error) });
    }
  }

  async function deleteComment(commentId: number) {
    setSaveState({ status: 'saving' });

    try {
      await fetchJson<null>(`/api/comments/${commentId}`, { method: 'DELETE' });
      setSaveState({ status: 'success', message: '댓글을 삭제했습니다.' });
      setCommentState((current) =>
        current.status === 'loaded'
          ? {
              status: 'loaded',
              comments: current.comments.filter((comment) => comment.id !== commentId),
            }
          : current,
      );
    } catch (error) {
      setSaveState({ status: 'error', message: formatApiError(error) });
    }
  }

  const isAuthenticated = auth.status === 'authenticated';

  return (
    <section className="comment-section" aria-label="댓글">
      <div className="comment-heading">
        <h3>댓글</h3>
        {commentState.status === 'loaded' ? <span>{commentState.comments.length}개</span> : null}
      </div>

      <CommentList
        auth={auth}
        commentState={commentState}
        isSaving={saveState.status === 'saving'}
        onDelete={deleteComment}
      />

      {isAuthenticated ? (
        <form className="comment-form" onSubmit={submitComment}>
          <label>
            <span>댓글 작성</span>
            <textarea
              required
              maxLength={1000}
              rows={3}
              value={content}
              onChange={(event) => setContent(event.target.value)}
            />
          </label>
          <button className="secondary-action" disabled={saveState.status === 'saving' || !content.trim()} type="submit">
            {saveState.status === 'saving' ? '처리 중...' : '등록'}
          </button>
        </form>
      ) : (
        <p className="comment-auth-note">댓글 작성은 로그인 후 가능합니다.</p>
      )}

      {saveState.status === 'error' ? (
        <div className="inline-message error" role="alert">
          {saveState.message}
        </div>
      ) : null}

      {saveState.status === 'success' ? <div className="inline-message success">{saveState.message}</div> : null}
    </section>
  );
}

function CommentList({
  auth,
  commentState,
  isSaving,
  onDelete,
}: {
  auth: AuthState;
  commentState: CommentListState;
  isSaving: boolean;
  onDelete: (commentId: number) => Promise<void>;
}) {
  if (commentState.status === 'loading') {
    return <p className="comment-muted">댓글을 불러오는 중입니다.</p>;
  }

  if (commentState.status === 'error') {
    return <p className="comment-error">{commentState.message}</p>;
  }

  if (commentState.comments.length === 0) {
    return <p className="comment-muted">아직 댓글이 없습니다.</p>;
  }

  return (
    <ul className="comment-list">
      {commentState.comments.map((comment) => {
        const canDelete =
          auth.status === 'authenticated' &&
          (auth.user.id === comment.userId || auth.user.role === 'ADMIN');

        return (
          <li className="comment-item" key={comment.id}>
            <div className="comment-body">
              <p>{comment.content}</p>
              <span>
                작성자 #{comment.userId} · {formatDateTime(comment.createdAt)}
              </span>
            </div>
            {canDelete ? (
              <button
                className="comment-delete"
                disabled={isSaving}
                type="button"
                onClick={() => {
                  void onDelete(comment.id);
                }}
              >
                삭제
              </button>
            ) : null}
          </li>
        );
      })}
    </ul>
  );
}
