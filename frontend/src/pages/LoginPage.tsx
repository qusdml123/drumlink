import { AuthResult } from '../features/auth/AuthResult';
import type { AuthState } from '../features/auth/types';
import { fetchJson } from '../shared/api/client';

export function LoginPage({
  auth,
  onAuthChange,
}: {
  auth: AuthState;
  onAuthChange: (auth: AuthState) => void;
}) {
  const params = new URLSearchParams(window.location.search);
  const loginFailed = params.has('error');

  async function logout() {
    await fetchJson<null>('/api/auth/logout', { method: 'POST' });
    onAuthChange({ status: 'anonymous' });
  }

  return (
    <section className="content-panel narrow" aria-labelledby="login-title">
      <p className="eyebrow">Authentication</p>
      <h1 id="login-title">카카오 로그인</h1>
      <p className="summary">
        버튼을 누르면 Spring Security의 Kakao OAuth2 시작 엔드포인트로 이동합니다.
        로그인 성공 후 백엔드가 JWT 쿠키를 발급하고 프론트로 돌아옵니다.
      </p>

      {loginFailed ? (
        <div className="result result-error" role="alert">
          <strong>로그인 실패</strong>
          <span>카카오 인증이 취소되었거나 백엔드 설정을 확인해야 합니다.</span>
        </div>
      ) : null}

      <AuthResult auth={auth} />

      <div className="action-row">
        {auth.status === 'authenticated' ? (
          <button className="secondary-action" type="button" onClick={logout}>
            로그아웃
          </button>
        ) : (
          <a className="kakao-action" href="/oauth2/authorization/kakao">
            카카오로 계속하기
          </a>
        )}
      </div>
    </section>
  );
}
