import { useEffect, useMemo, useState } from 'react';

import { AuthBadge } from './features/auth/AuthBadge';
import { fetchCurrentUser } from './features/auth/api';
import type { AuthState } from './features/auth/types';
import { fetchHealth } from './features/health/api';
import type { HealthState } from './features/health/types';
import { RecruitMatchPage } from './features/matching/RecruitMatchPage';
import { PostsPage } from './features/posts/PostsPage';
import { ProfilePage } from './features/profile/ProfilePage';
import { HomePage } from './pages/HomePage';
import { LoginPage } from './pages/LoginPage';
import { navItems } from './shared/constants/options';

type AppRoute = 'home' | 'login' | 'profile' | 'posts' | 'recruit-matches';

function getRoute(): AppRoute {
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

  if (/^\/recruits\/\d+\/matches$/.test(pathname)) {
    return 'recruit-matches';
  }

  return 'home';
}

function getRecruitPostIdFromRoute() {
  const match = window.location.pathname.match(/^\/recruits\/(\d+)\/matches$/);
  return match ? Number(match[1]) : null;
}

export default function App() {
  const [route, setRoute] = useState<AppRoute>(getRoute);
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
      case 'recruit-matches':
        return <RecruitMatchPage auth={auth} recruitPostId={getRecruitPostIdFromRoute()} />;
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
