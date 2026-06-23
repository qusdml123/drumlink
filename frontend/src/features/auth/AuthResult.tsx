import type { AuthState } from './types';

export function AuthResult({ auth }: { auth: AuthState }) {
  if (auth.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        로그인 상태 확인 중
      </div>
    );
  }

  if (auth.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>인증 상태 확인 실패</strong>
        <span>{auth.message}</span>
      </div>
    );
  }

  if (auth.status === 'anonymous') {
    return (
      <div className="result result-muted">
        <strong>로그인 전</strong>
        <span>카카오 로그인 후 `/api/auth/me` 응답을 이 영역에서 확인합니다.</span>
      </div>
    );
  }

  return (
    <div className="result result-success vertical">
      <strong>로그인됨: {auth.user.nickname}</strong>
      <span>
        {auth.user.email ?? '이메일 없음'} · {auth.user.provider} · {auth.user.role}
      </span>
    </div>
  );
}
