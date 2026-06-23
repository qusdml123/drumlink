import { useEffect, useState } from 'react';

import type { AuthState } from '../auth/types';
import { formatApiError } from '../../shared/api/client';
import { ApiRequestError } from '../../shared/types/api';
import { AppLink } from '../../shared/router/AppLink';
import { fetchRecruitMatches } from './api';
import { RecruitMatchResult } from './RecruitMatchResult';
import type { RecruitMatchState } from './types';

export function RecruitMatchPage({
  auth,
  recruitPostId,
}: {
  auth: AuthState;
  recruitPostId: number | null;
}) {
  const [matchState, setMatchState] = useState<RecruitMatchState>({ status: 'idle' });

  useEffect(() => {
    if (auth.status === 'loading') {
      setMatchState({ status: 'idle' });
      return;
    }

    if (auth.status === 'anonymous') {
      setMatchState({ status: 'unauthorized' });
      return;
    }

    if (auth.status === 'error') {
      setMatchState({ status: 'error', message: auth.message });
      return;
    }

    if (!recruitPostId) {
      setMatchState({ status: 'error', message: '모집글 ID를 확인하지 못했습니다.' });
      return;
    }

    const postId = recruitPostId;
    let ignore = false;

    async function loadMatches() {
      setMatchState({ status: 'loading' });

      try {
        const response = await fetchRecruitMatches(postId);

        if (!ignore) {
          setMatchState({
            status: 'loaded',
            matches: response.data ?? {
              requestId: `recruit-${postId}`,
              results: [],
              fallbackUsed: false,
              warnings: [],
            },
          });
        }
      } catch (error) {
        if (ignore) {
          return;
        }

        if (error instanceof ApiRequestError && error.status === 401) {
          setMatchState({ status: 'unauthorized' });
          return;
        }

        setMatchState({ status: 'error', message: formatApiError(error) });
      }
    }

    void loadMatches();

    return () => {
      ignore = true;
    };
  }, [auth, recruitPostId]);

  return (
    <section className="content-panel match-page" aria-labelledby="matches-title">
      <p className="eyebrow">Recruitment Matches</p>
      <h1 id="matches-title">추천 드러머</h1>
      <p className="summary">
        모집글 #{recruitPostId ?? '-'} 조건을 기준으로 공개 드러머 프로필을 추천합니다.
      </p>

      <div className="action-row">
        <AppLink className="secondary-action" href="/posts">
          게시글로 돌아가기
        </AppLink>
      </div>

      <RecruitMatchResult matchState={matchState} />
    </section>
  );
}
