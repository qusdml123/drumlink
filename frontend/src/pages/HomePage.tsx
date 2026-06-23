import { AuthResult } from '../features/auth/AuthResult';
import type { AuthState } from '../features/auth/types';
import { HealthResult } from '../features/health/HealthResult';
import type { HealthState } from '../features/health/types';
import { AppLink } from '../shared/router/AppLink';

export function HomePage({ auth, health }: { auth: AuthState; health: HealthState }) {
  return (
    <section className="hero-layout" aria-labelledby="page-title">
      <div className="hero-copy">
        <p className="eyebrow">DrumLink MVP</p>
        <h1 id="page-title">드러머와 밴드를 연결하는 매칭 플랫폼</h1>
        <p className="summary">
          지금 단계에서는 카카오 로그인과 프로필 API를 브라우저에서 검증할 수 있는
          최소 프론트 흐름을 먼저 만들고 있습니다.
        </p>
        <div className="action-row">
          {auth.status === 'authenticated' ? (
            <AppLink className="primary-action" href="/profile">
              내 프로필 확인
            </AppLink>
          ) : (
            <AppLink className="primary-action" href="/login">
              카카오 로그인 테스트
            </AppLink>
          )}
          <AppLink className="secondary-action" href="/posts">
            게시글 화면 보기
          </AppLink>
        </div>
      </div>

      <div className="status-stack">
        <HealthResult health={health} />
        <AuthResult auth={auth} />
      </div>
    </section>
  );
}
