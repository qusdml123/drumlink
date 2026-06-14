import { useEffect, useMemo, useState } from 'react';

type ApiResponse<T> = {
  success: boolean;
  data: T | null;
  error: {
    code: string;
    message: string;
  } | null;
};

type AuthUser = {
  id: number;
  email: string | null;
  provider: 'KAKAO';
  providerId: string;
  nickname: string;
  role: 'USER' | 'ADMIN';
};

type AuthState =
  | { status: 'loading' }
  | { status: 'authenticated'; user: AuthUser }
  | { status: 'anonymous' }
  | { status: 'error'; message: string };

type HealthState =
  | { status: 'loading' }
  | { status: 'success'; backendStatus: string; timestamp: string }
  | { status: 'error'; message: string };

const navItems = [
  { href: '/', label: '홈' },
  { href: '/login', label: '로그인' },
  { href: '/profile', label: '내 프로필' },
  { href: '/posts', label: '게시글' },
];

async function fetchJson<T>(path: string, init?: RequestInit): Promise<ApiResponse<T>> {
  const response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...init?.headers,
    },
  });

  if (!response.ok) {
    throw new Error(`Request failed with status ${response.status}`);
  }

  return response.json() as Promise<ApiResponse<T>>;
}

async function fetchHealth(): Promise<HealthState> {
  try {
    const response = await fetchJson<{ status?: string; timestamp?: string }>('/api/health');
    const healthData = response.data;

    return {
      status: 'success',
      backendStatus: healthData?.status ?? 'UNKNOWN',
      timestamp: healthData?.timestamp ?? '',
    };
  } catch (error) {
    return {
      status: 'error',
      message: error instanceof Error ? error.message : 'Health check failed',
    };
  }
}

async function fetchCurrentUser(): Promise<AuthState> {
  try {
    const response = await fetch('/api/auth/me');

    if (response.status === 401) {
      return { status: 'anonymous' };
    }

    if (!response.ok) {
      return {
        status: 'error',
        message: `Auth check failed with status ${response.status}`,
      };
    }

    const body = (await response.json()) as ApiResponse<AuthUser>;

    if (!body.data) {
      return { status: 'anonymous' };
    }

    return {
      status: 'authenticated',
      user: body.data,
    };
  } catch (error) {
    return {
      status: 'error',
      message: error instanceof Error ? error.message : 'Auth check failed',
    };
  }
}

function getRoute() {
  const pathname = window.location.pathname;

  if (pathname === '/login') {
    return 'login';
  }

  if (pathname === '/profile') {
    return 'profile';
  }

  if (pathname === '/posts') {
    return 'posts';
  }

  return 'home';
}

export default function App() {
  const [route, setRoute] = useState(getRoute);
  const [health, setHealth] = useState<HealthState>({ status: 'loading' });
  const [auth, setAuth] = useState<AuthState>({ status: 'loading' });

  useEffect(() => {
    void fetchHealth().then(setHealth);
    void fetchCurrentUser().then(setAuth);
  }, []);

  useEffect(() => {
    const onPopState = () => setRoute(getRoute());
    window.addEventListener('popstate', onPopState);

    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const page = useMemo(() => {
    switch (route) {
      case 'login':
        return <LoginPage auth={auth} onAuthChange={setAuth} />;
      case 'profile':
        return <ProfilePage auth={auth} />;
      case 'posts':
        return <PostsPage />;
      default:
        return <HomePage auth={auth} health={health} />;
    }
  }, [auth, health, route]);

  function navigate(href: string) {
    window.history.pushState(null, '', href);
    setRoute(getRoute());
  }

  return (
    <div className="app-shell">
      <header className="site-header">
        <button className="brand" type="button" onClick={() => navigate('/')}>
          DrumLink
        </button>
        <nav className="nav-links" aria-label="주요 메뉴">
          {navItems.map((item) => (
            <button
              className={window.location.pathname === item.href ? 'nav-link active' : 'nav-link'}
              key={item.href}
              type="button"
              onClick={() => navigate(item.href)}
            >
              {item.label}
            </button>
          ))}
        </nav>
        <AuthBadge auth={auth} />
      </header>

      <main className="page-shell">{page}</main>
    </div>
  );
}

function HomePage({ auth, health }: { auth: AuthState; health: HealthState }) {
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
            <a className="primary-action" href="/profile">
              내 프로필 확인
            </a>
          ) : (
            <a className="primary-action" href="/login">
              카카오 로그인 테스트
            </a>
          )}
          <a className="secondary-action" href="/posts">
            게시글 화면 보기
          </a>
        </div>
      </div>

      <div className="status-stack">
        <HealthResult health={health} />
        <AuthResult auth={auth} />
      </div>
    </section>
  );
}

function LoginPage({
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

function ProfilePage({ auth }: { auth: AuthState }) {
  return (
    <section className="content-panel" aria-labelledby="profile-title">
      <p className="eyebrow">Profile</p>
      <h1 id="profile-title">내 드러머 프로필</h1>

      {auth.status === 'authenticated' ? (
        <>
          <p className="summary">
            로그인 확인이 끝났습니다. 다음 프론트 작업에서 이 화면에
            `POST /api/profiles/me`, `PUT /api/profiles/me`, `GET /api/profiles/me`
            폼을 붙이면 됩니다.
          </p>
          <UserDetails user={auth.user} />
        </>
      ) : (
        <>
          <p className="summary">프로필을 만들려면 먼저 카카오 로그인이 필요합니다.</p>
          <a className="primary-action" href="/login">
            로그인하러 가기
          </a>
        </>
      )}
    </section>
  );
}

function PostsPage() {
  return (
    <section className="content-panel" aria-labelledby="posts-title">
      <p className="eyebrow">Community</p>
      <h1 id="posts-title">게시글</h1>
      <p className="summary">
        게시글 API가 아직 없어서 화면만 먼저 열어둔 상태입니다. 다음 백엔드 작업은
        `POST /api/posts`, `GET /api/posts`, `GET /api/posts/{'{postId}'}` 구현입니다.
      </p>
      <div className="placeholder-grid">
        <PlaceholderCard title="공연 홍보" body="공연 일정, 장소, 티켓 정보를 보여줄 영역" />
        <PlaceholderCard title="드러머 PR" body="드러머 자기소개와 링크를 보여줄 영역" />
        <PlaceholderCard title="멤버 모집" body="밴드 모집글과 매칭 결과로 이어질 영역" />
      </div>
    </section>
  );
}

function AuthBadge({ auth }: { auth: AuthState }) {
  if (auth.status === 'authenticated') {
    return <span className="auth-badge">{auth.user.nickname}</span>;
  }

  if (auth.status === 'loading') {
    return <span className="auth-badge muted">확인 중</span>;
  }

  return <span className="auth-badge muted">비로그인</span>;
}

function HealthResult({ health }: { health: HealthState }) {
  if (health.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        백엔드 상태 확인 중
      </div>
    );
  }

  if (health.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>백엔드 연결 실패</strong>
        <span>{health.message}</span>
      </div>
    );
  }

  return (
    <div className="result result-success">
      <strong>Backend status: {health.backendStatus}</strong>
      <span>{health.timestamp || 'timestamp 없음'}</span>
    </div>
  );
}

function AuthResult({ auth }: { auth: AuthState }) {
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

function UserDetails({ user }: { user: AuthUser }) {
  return (
    <dl className="detail-list">
      <div>
        <dt>User ID</dt>
        <dd>{user.id}</dd>
      </div>
      <div>
        <dt>Email</dt>
        <dd>{user.email ?? '없음'}</dd>
      </div>
      <div>
        <dt>Provider</dt>
        <dd>{user.provider}</dd>
      </div>
      <div>
        <dt>Role</dt>
        <dd>{user.role}</dd>
      </div>
    </dl>
  );
}

function PlaceholderCard({ title, body }: { title: string; body: string }) {
  return (
    <article className="placeholder-card">
      <h2>{title}</h2>
      <p>{body}</p>
    </article>
  );
}
