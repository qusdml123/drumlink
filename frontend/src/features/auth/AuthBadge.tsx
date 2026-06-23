import type { AuthState } from './types';

export function AuthBadge({ auth }: { auth: AuthState }) {
  if (auth.status === 'authenticated') {
    return <span className="auth-badge">{auth.user.nickname}</span>;
  }

  if (auth.status === 'loading') {
    return <span className="auth-badge muted">확인 중</span>;
  }

  return <span className="auth-badge muted">비로그인</span>;
}
