import { RecruitMatchCard } from './RecruitMatchCard';
import { AppLink } from '../../shared/router/AppLink';
import type { RecruitMatchState } from './types';

export function RecruitMatchResult({ matchState }: { matchState: RecruitMatchState }) {
  if (matchState.status === 'idle' || matchState.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        추천 결과를 불러오는 중
      </div>
    );
  }

  if (matchState.status === 'unauthorized') {
    return (
      <div className="result result-muted vertical">
        <strong>로그인이 필요합니다</strong>
        <span>추천 결과는 카카오 로그인 후 확인할 수 있습니다.</span>
        <AppLink className="primary-action" href="/login">
          로그인하러 가기
        </AppLink>
      </div>
    );
  }

  if (matchState.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>추천 결과 조회 실패</strong>
        <span>{matchState.message}</span>
      </div>
    );
  }

  const { matches } = matchState;
  const warnings = matches.warnings ?? [];

  return (
    <div className="match-section">
      <div className={matches.fallbackUsed ? 'result result-muted vertical' : 'result result-success vertical'}>
        <strong>{matches.fallbackUsed ? 'Fallback 매칭 사용' : 'AI 매칭 응답 사용'}</strong>
        <span>
          요청 ID {matches.requestId} · 결과 {matches.results.length}명
        </span>
      </div>

      {warnings.length > 0 ? (
        <div className="result result-muted vertical">
          <strong>주의 메시지</strong>
          <ul className="plain-list">
            {warnings.map((warning) => (
              <li key={warning}>{warning}</li>
            ))}
          </ul>
        </div>
      ) : null}

      {matches.results.length === 0 ? (
        <div className="result result-muted vertical">
          <strong>추천 후보 없음</strong>
          <span>공개 프로필 후보가 없거나 마감된 모집글일 수 있습니다.</span>
        </div>
      ) : (
        <div className="match-list">
          {matches.results.map((match) => (
            <RecruitMatchCard key={match.profileId} match={match} />
          ))}
        </div>
      )}
    </div>
  );
}
