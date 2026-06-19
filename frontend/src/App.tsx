import { type FormEvent, useEffect, useMemo, useState } from 'react';

type ApiResponse<T> = {
  success: boolean;
  data: T | null;
  error: {
    code: string;
    message: string;
    fieldErrors?: {
      field: string;
      message: string;
    }[];
  } | null;
};

class ApiRequestError extends Error {
  readonly status: number;
  readonly errorBody: ApiResponse<unknown>['error'];

  constructor(status: number, message: string, errorBody: ApiResponse<unknown>['error'] = null) {
    super(message);
    this.name = 'ApiRequestError';
    this.status = status;
    this.errorBody = errorBody;
  }
}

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

type Genre =
  | 'ROCK'
  | 'POP'
  | 'JAZZ'
  | 'FUNK'
  | 'METAL'
  | 'PUNK'
  | 'RNB'
  | 'HIPHOP'
  | 'LATIN'
  | 'FUSION'
  | 'ETC';

type AvailableDay =
  | 'MONDAY'
  | 'TUESDAY'
  | 'WEDNESDAY'
  | 'THURSDAY'
  | 'FRIDAY'
  | 'SATURDAY'
  | 'SUNDAY';

type ProfilePayload = {
  region: string;
  careerYears: number;
  genres: Genre[];
  introduction: string | null;
  youtubeUrl: string | null;
  instagramUrl: string | null;
  availableDays: AvailableDay[];
  isPublic: boolean;
};

type ProfileResponse = ProfilePayload & {
  id: number;
  userId: number;
  createdAt: string;
  updatedAt: string;
};

type PostCategory = 'PERFORMANCE' | 'DRUMMER_PR' | 'RECRUIT';
type RecruitmentStatus = 'OPEN' | 'CLOSED';

type PerformancePostPayload = {
  performanceDate: string;
  venue: string;
  ticketPrice: number | null;
  posterImageUrl: string | null;
};

type RecruitPostPayload = {
  bandName: string;
  genre: Genre;
  region: string;
  requiredCareerYears: number;
  practiceDay: AvailableDay;
  contactMethod: string;
  recruitmentStatus: RecruitmentStatus;
};

type PostPayload = {
  category: PostCategory;
  title: string;
  content: string;
  region: string | null;
  performance: PerformancePostPayload | null;
  recruit: RecruitPostPayload | null;
};

type PostResponse = {
  id: number;
  userId: number;
  category: PostCategory;
  title: string;
  content: string;
  region: string | null;
  viewCount: number;
  performance: (PerformancePostPayload & { id: number }) | null;
  recruit: (RecruitPostPayload & { id: number }) | null;
  createdAt: string;
  updatedAt: string;
};

type CommentResponse = {
  id: number;
  postId: number;
  userId: number;
  content: string;
  createdAt: string;
};

type PostListState =
  | { status: 'loading' }
  | { status: 'loaded'; posts: PostResponse[] }
  | { status: 'error'; message: string };

type CommentListState =
  | { status: 'loading' }
  | { status: 'loaded'; comments: CommentResponse[] }
  | { status: 'error'; message: string };

type ProfileLoadState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'missing' }
  | { status: 'loaded'; profile: ProfileResponse }
  | { status: 'error'; message: string };

type SaveState =
  | { status: 'idle' }
  | { status: 'saving' }
  | { status: 'success'; message: string }
  | { status: 'error'; message: string };

const navItems = [
  { href: '/', label: '홈' },
  { href: '/login', label: '로그인' },
  { href: '/profile', label: '내 프로필' },
  { href: '/posts', label: '게시글' },
];

const genres: { value: Genre; label: string }[] = [
  { value: 'ROCK', label: 'Rock' },
  { value: 'POP', label: 'Pop' },
  { value: 'JAZZ', label: 'Jazz' },
  { value: 'FUNK', label: 'Funk' },
  { value: 'METAL', label: 'Metal' },
  { value: 'PUNK', label: 'Punk' },
  { value: 'RNB', label: 'R&B' },
  { value: 'HIPHOP', label: 'Hip-hop' },
  { value: 'LATIN', label: 'Latin' },
  { value: 'FUSION', label: 'Fusion' },
  { value: 'ETC', label: 'Etc' },
];

const availableDays: { value: AvailableDay; label: string }[] = [
  { value: 'MONDAY', label: '월' },
  { value: 'TUESDAY', label: '화' },
  { value: 'WEDNESDAY', label: '수' },
  { value: 'THURSDAY', label: '목' },
  { value: 'FRIDAY', label: '금' },
  { value: 'SATURDAY', label: '토' },
  { value: 'SUNDAY', label: '일' },
];

const postCategories: { value: PostCategory; label: string }[] = [
  { value: 'PERFORMANCE', label: '공연 홍보' },
  { value: 'DRUMMER_PR', label: '드러머 PR' },
  { value: 'RECRUIT', label: '멤버 모집' },
];

const recruitmentStatuses: { value: RecruitmentStatus; label: string }[] = [
  { value: 'OPEN', label: '모집 중' },
  { value: 'CLOSED', label: '마감' },
];

async function fetchJson<T>(
  path: string,
  init?: RequestInit,
  options: { retryOnUnauthorized?: boolean } = { retryOnUnauthorized: true },
): Promise<ApiResponse<T>> {
  let response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...init?.headers,
    },
  });

  if (response.status === 401 && options.retryOnUnauthorized && path !== '/api/auth/refresh') {
    const refreshed = await refreshAuth();

    if (refreshed) {
      response = await fetch(path, {
        ...init,
        headers: {
          'Content-Type': 'application/json',
          ...init?.headers,
        },
      });
    }
  }

  if (!response.ok) {
    let errorBody: ApiResponse<unknown>['error'] = null;

    try {
      const body = (await response.json()) as ApiResponse<unknown>;
      errorBody = body.error;
    } catch {
      errorBody = null;
    }

    throw new ApiRequestError(
      response.status,
      errorBody?.message ?? `Request failed with status ${response.status}`,
      errorBody,
    );
  }

  return response.json() as Promise<ApiResponse<T>>;
}

async function refreshAuth() {
  try {
    const response = await fetch('/api/auth/refresh', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
    });

    return response.ok;
  } catch {
    return false;
  }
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
    let response = await fetch('/api/auth/me');

    if (response.status === 401) {
      const refreshed = await refreshAuth();

      if (!refreshed) {
        return { status: 'anonymous' };
      }

      response = await fetch('/api/auth/me');

      if (response.status === 401) {
        return { status: 'anonymous' };
      }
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

function emptyToNull(value: string) {
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : null;
}

function formatApiError(error: unknown) {
  if (error instanceof ApiRequestError) {
    const fieldMessage = error.errorBody?.fieldErrors
      ?.map((fieldError) => `${fieldError.field}: ${fieldError.message}`)
      .join(', ');

    return fieldMessage ?? error.message;
  }

  return error instanceof Error ? error.message : '요청을 처리하지 못했습니다.';
}

function toggleValue<T>(values: T[], value: T) {
  if (values.includes(value)) {
    return values.filter((item) => item !== value);
  }

  return [...values, value];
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
        return <PostsPage auth={auth} />;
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
  const [profileState, setProfileState] = useState<ProfileLoadState>({ status: 'idle' });
  const [saveState, setSaveState] = useState<SaveState>({ status: 'idle' });

  useEffect(() => {
    if (auth.status !== 'authenticated') {
      setProfileState({ status: 'idle' });
      setSaveState({ status: 'idle' });
      return;
    }

    let ignore = false;

    async function loadProfile() {
      setProfileState({ status: 'loading' });
      setSaveState({ status: 'idle' });

      try {
        const response = await fetchJson<ProfileResponse>('/api/profiles/me');

        if (!ignore) {
          if (response.data) {
            setProfileState({ status: 'loaded', profile: response.data });
          } else {
            setProfileState({ status: 'missing' });
          }
        }
      } catch (error) {
        if (ignore) {
          return;
        }

        if (error instanceof ApiRequestError && error.status === 404) {
          setProfileState({ status: 'missing' });
          return;
        }

        setProfileState({
          status: 'error',
          message: error instanceof Error ? error.message : '프로필을 불러오지 못했습니다.',
        });
      }
    }

    void loadProfile();

    return () => {
      ignore = true;
    };
  }, [auth.status]);

  async function saveProfile(payload: ProfilePayload) {
    const isUpdate = profileState.status === 'loaded';
    setSaveState({ status: 'saving' });

    try {
      const response = await fetchJson<ProfileResponse>('/api/profiles/me', {
        method: isUpdate ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });

      if (response.data) {
        setProfileState({ status: 'loaded', profile: response.data });
        setSaveState({
          status: 'success',
          message: isUpdate ? '프로필을 수정했습니다.' : '프로필을 생성했습니다.',
        });
      }
    } catch (error) {
      setSaveState({
        status: 'error',
        message: formatApiError(error),
      });
    }
  }

  return (
    <section className="content-panel" aria-labelledby="profile-title">
      <p className="eyebrow">Profile</p>
      <h1 id="profile-title">내 드러머 프로필</h1>

      {auth.status !== 'authenticated' ? (
        <>
          <p className="summary">프로필을 만들려면 먼저 카카오 로그인이 필요합니다.</p>
          <a className="primary-action" href="/login">
            로그인하러 가기
          </a>
        </>
      ) : (
        <>
          <UserDetails user={auth.user} />
          <ProfileEditor
            profileState={profileState}
            saveState={saveState}
            onSubmit={saveProfile}
          />
        </>
      )}
    </section>
  );
}

function ProfileEditor({
  profileState,
  saveState,
  onSubmit,
}: {
  profileState: ProfileLoadState;
  saveState: SaveState;
  onSubmit: (payload: ProfilePayload) => Promise<void>;
}) {
  if (profileState.status === 'loading' || profileState.status === 'idle') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        프로필을 불러오는 중
      </div>
    );
  }

  if (profileState.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>프로필 조회 실패</strong>
        <span>{profileState.message}</span>
      </div>
    );
  }

  const profile = profileState.status === 'loaded' ? profileState.profile : null;

  return (
    <div className="profile-section">
      <div>
        <h2>{profile ? '프로필 수정' : '프로필 생성'}</h2>
        <p>
          {profile
            ? '현재 공개 프로필 정보를 수정합니다.'
            : '아직 드러머 프로필이 없습니다. 첫 프로필을 만들면 공개 검색과 매칭에 사용할 수 있습니다.'}
        </p>
      </div>

      <ProfileForm
        key={profile?.id ?? 'new-profile'}
        initialProfile={profile}
        isSaving={saveState.status === 'saving'}
        onSubmit={onSubmit}
      />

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
    </div>
  );
}

function ProfileForm({
  initialProfile,
  isSaving,
  onSubmit,
}: {
  initialProfile: ProfileResponse | null;
  isSaving: boolean;
  onSubmit: (payload: ProfilePayload) => Promise<void>;
}) {
  const [region, setRegion] = useState(initialProfile?.region ?? '');
  const [careerYears, setCareerYears] = useState(String(initialProfile?.careerYears ?? 0));
  const [selectedGenres, setSelectedGenres] = useState<Genre[]>(initialProfile?.genres ?? ['ROCK']);
  const [introduction, setIntroduction] = useState(initialProfile?.introduction ?? '');
  const [youtubeUrl, setYoutubeUrl] = useState(initialProfile?.youtubeUrl ?? '');
  const [instagramUrl, setInstagramUrl] = useState(initialProfile?.instagramUrl ?? '');
  const [selectedDays, setSelectedDays] = useState<AvailableDay[]>(
    initialProfile?.availableDays ?? ['SATURDAY'],
  );
  const [isPublic, setIsPublic] = useState(initialProfile?.isPublic ?? true);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    await onSubmit({
      region: region.trim(),
      careerYears: Number(careerYears),
      genres: selectedGenres,
      introduction: emptyToNull(introduction),
      youtubeUrl: emptyToNull(youtubeUrl),
      instagramUrl: emptyToNull(instagramUrl),
      availableDays: selectedDays,
      isPublic,
    });
  }

  return (
    <form className="profile-form" onSubmit={handleSubmit}>
      <label className="field">
        <span>활동 지역</span>
        <input
          required
          maxLength={100}
          placeholder="예: 서울, 경기, 부산"
          value={region}
          onChange={(event) => setRegion(event.target.value)}
        />
      </label>

      <label className="field">
        <span>경력 연차</span>
        <input
          required
          min={0}
          max={80}
          type="number"
          value={careerYears}
          onChange={(event) => setCareerYears(event.target.value)}
        />
      </label>

      <fieldset className="field">
        <legend>장르</legend>
        <div className="choice-grid">
          {genres.map((genre) => (
            <label className="choice" key={genre.value}>
              <input
                checked={selectedGenres.includes(genre.value)}
                type="checkbox"
                onChange={() => setSelectedGenres(toggleValue(selectedGenres, genre.value))}
              />
              <span>{genre.label}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <label className="field wide">
        <span>소개</span>
        <textarea
          maxLength={2000}
          rows={5}
          placeholder="연주 스타일, 선호하는 팀 분위기, 공연/합주 경험 등을 적어주세요."
          value={introduction}
          onChange={(event) => setIntroduction(event.target.value)}
        />
      </label>

      <label className="field">
        <span>YouTube URL</span>
        <input
          maxLength={500}
          placeholder="https://youtube.com/..."
          value={youtubeUrl}
          onChange={(event) => setYoutubeUrl(event.target.value)}
        />
      </label>

      <label className="field">
        <span>Instagram URL</span>
        <input
          maxLength={500}
          placeholder="https://instagram.com/..."
          value={instagramUrl}
          onChange={(event) => setInstagramUrl(event.target.value)}
        />
      </label>

      <fieldset className="field wide">
        <legend>가능 요일</legend>
        <div className="choice-grid compact">
          {availableDays.map((day) => (
            <label className="choice" key={day.value}>
              <input
                checked={selectedDays.includes(day.value)}
                type="checkbox"
                onChange={() => setSelectedDays(toggleValue(selectedDays, day.value))}
              />
              <span>{day.label}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <label className="switch-field wide">
        <input
          checked={isPublic}
          type="checkbox"
          onChange={(event) => setIsPublic(event.target.checked)}
        />
        <span>
          <strong>공개 프로필</strong>
          <small>켜두면 다른 사용자가 검색과 매칭 결과에서 볼 수 있습니다.</small>
        </span>
      </label>

      <div className="form-actions">
        <button
          className="primary-action"
          disabled={isSaving || selectedGenres.length === 0 || selectedDays.length === 0}
          type="submit"
        >
          {isSaving ? '저장 중...' : initialProfile ? '프로필 수정' : '프로필 생성'}
        </button>
      </div>
    </form>
  );
}

function PostsPage({ auth }: { auth: AuthState }) {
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

function PostCreateForm({
  isSaving,
  onSubmit,
}: {
  isSaving: boolean;
  onSubmit: (payload: PostPayload) => Promise<void>;
}) {
  const [category, setCategory] = useState<PostCategory>('DRUMMER_PR');
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [region, setRegion] = useState('');
  const [performanceDate, setPerformanceDate] = useState('');
  const [venue, setVenue] = useState('');
  const [ticketPrice, setTicketPrice] = useState('');
  const [posterImageUrl, setPosterImageUrl] = useState('');
  const [bandName, setBandName] = useState('');
  const [recruitGenre, setRecruitGenre] = useState<Genre>('ROCK');
  const [recruitRegion, setRecruitRegion] = useState('');
  const [requiredCareerYears, setRequiredCareerYears] = useState('0');
  const [practiceDay, setPracticeDay] = useState<AvailableDay>('SATURDAY');
  const [contactMethod, setContactMethod] = useState('');
  const [recruitmentStatus, setRecruitmentStatus] = useState<RecruitmentStatus>('OPEN');

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    await onSubmit({
      category,
      title: title.trim(),
      content: content.trim(),
      region: emptyToNull(region),
      performance:
        category === 'PERFORMANCE'
          ? {
              performanceDate,
              venue: venue.trim(),
              ticketPrice: ticketPrice.trim() ? Number(ticketPrice) : null,
              posterImageUrl: emptyToNull(posterImageUrl),
            }
          : null,
      recruit:
        category === 'RECRUIT'
          ? {
              bandName: bandName.trim(),
              genre: recruitGenre,
              region: recruitRegion.trim(),
              requiredCareerYears: Number(requiredCareerYears),
              practiceDay,
              contactMethod: contactMethod.trim(),
              recruitmentStatus,
            }
          : null,
    });

    setTitle('');
    setContent('');
    setRegion('');
    setPerformanceDate('');
    setVenue('');
    setTicketPrice('');
    setPosterImageUrl('');
    setBandName('');
    setRecruitRegion('');
    setRequiredCareerYears('0');
    setContactMethod('');
  }

  return (
    <form className="post-form" onSubmit={handleSubmit}>
      <div className="form-heading">
        <h2>새 게시글</h2>
        <p>카테고리에 맞춰 먼저 공통 게시글로 등록합니다.</p>
      </div>

      <label className="field">
        <span>카테고리</span>
        <select value={category} onChange={(event) => setCategory(event.target.value as PostCategory)}>
          {postCategories.map((item) => (
            <option key={item.value} value={item.value}>
              {item.label}
            </option>
          ))}
        </select>
      </label>

      <label className="field">
        <span>지역</span>
        <input
          maxLength={100}
          placeholder="예: 서울"
          value={region}
          onChange={(event) => setRegion(event.target.value)}
        />
      </label>

      <label className="field wide">
        <span>제목</span>
        <input
          required
          maxLength={200}
          value={title}
          onChange={(event) => setTitle(event.target.value)}
        />
      </label>

      <label className="field wide">
        <span>내용</span>
        <textarea
          required
          maxLength={10000}
          rows={5}
          value={content}
          onChange={(event) => setContent(event.target.value)}
        />
      </label>

      {category === 'PERFORMANCE' ? (
        <>
          <label className="field">
            <span>공연 일시</span>
            <input
              required
              type="datetime-local"
              value={performanceDate}
              onChange={(event) => setPerformanceDate(event.target.value)}
            />
          </label>
          <label className="field">
            <span>공연 장소</span>
            <input
              required
              maxLength={200}
              placeholder="예: 롤링홀"
              value={venue}
              onChange={(event) => setVenue(event.target.value)}
            />
          </label>
          <label className="field">
            <span>티켓 가격</span>
            <input
              min={0}
              type="number"
              value={ticketPrice}
              onChange={(event) => setTicketPrice(event.target.value)}
            />
          </label>
          <label className="field">
            <span>포스터 이미지 URL</span>
            <input
              maxLength={500}
              placeholder="https://..."
              value={posterImageUrl}
              onChange={(event) => setPosterImageUrl(event.target.value)}
            />
          </label>
        </>
      ) : null}

      {category === 'RECRUIT' ? (
        <>
          <label className="field">
            <span>밴드명</span>
            <input
              required
              maxLength={100}
              value={bandName}
              onChange={(event) => setBandName(event.target.value)}
            />
          </label>
          <label className="field">
            <span>모집 장르</span>
            <select value={recruitGenre} onChange={(event) => setRecruitGenre(event.target.value as Genre)}>
              {genres.map((genre) => (
                <option key={genre.value} value={genre.value}>
                  {genre.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>모집 지역</span>
            <input
              required
              maxLength={100}
              placeholder="예: 서울"
              value={recruitRegion}
              onChange={(event) => setRecruitRegion(event.target.value)}
            />
          </label>
          <label className="field">
            <span>필요 경력</span>
            <input
              min={0}
              max={80}
              required
              type="number"
              value={requiredCareerYears}
              onChange={(event) => setRequiredCareerYears(event.target.value)}
            />
          </label>
          <label className="field">
            <span>합주 요일</span>
            <select value={practiceDay} onChange={(event) => setPracticeDay(event.target.value as AvailableDay)}>
              {availableDays.map((day) => (
                <option key={day.value} value={day.value}>
                  {day.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>모집 상태</span>
            <select
              value={recruitmentStatus}
              onChange={(event) => setRecruitmentStatus(event.target.value as RecruitmentStatus)}
            >
              {recruitmentStatuses.map((status) => (
                <option key={status.value} value={status.value}>
                  {status.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field wide">
            <span>연락 방법</span>
            <input
              required
              maxLength={255}
              placeholder="예: 카카오 오픈채팅 링크, 인스타 DM"
              value={contactMethod}
              onChange={(event) => setContactMethod(event.target.value)}
            />
          </label>
        </>
      ) : null}

      <div className="form-actions">
        <button className="primary-action" disabled={isSaving} type="submit">
          {isSaving ? '등록 중...' : '게시글 등록'}
        </button>
      </div>
    </form>
  );
}

function PostList({ auth, postState }: { auth: AuthState; postState: PostListState }) {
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
          ) : null}
          <PostComments auth={auth} postId={post.id} />
        </article>
      ))}
    </div>
  );
}

function PostComments({ auth, postId }: { auth: AuthState; postId: number }) {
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

      {saveState.status === 'success' ? (
        <div className="inline-message success">
          {saveState.message}
        </div>
      ) : null}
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

function labelForPostCategory(category: PostCategory) {
  return postCategories.find((item) => item.value === category)?.label ?? category;
}

function labelForGenre(genre: Genre) {
  return genres.find((item) => item.value === genre)?.label ?? genre;
}

function labelForAvailableDay(day: AvailableDay) {
  return availableDays.find((item) => item.value === day)?.label ?? day;
}

function labelForRecruitmentStatus(status: RecruitmentStatus) {
  return recruitmentStatuses.find((item) => item.value === status)?.label ?? status;
}

function formatDateTime(value: string) {
  if (!value) {
    return '';
  }

  return value.replace('T', ' ').slice(0, 16);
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
