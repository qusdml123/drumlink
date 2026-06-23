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
import { AppLink } from './shared/router/AppLink';
import { navigateTo, parseRoute } from './shared/router/router';

export default function App() {
  const [pathname, setPathname] = useState(window.location.pathname);
  const [health, setHealth] = useState<HealthState>({ status: 'loading' });
  const [auth, setAuth] = useState<AuthState>({ status: 'loading' });

  useEffect(() => {
    void fetchHealth().then(setHealth);
    void fetchCurrentUser().then(setAuth);
  }, []);

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname);
    window.addEventListener('popstate', onPopState);

    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const route = useMemo(() => parseRoute(pathname), [pathname]);

  const page = useMemo(() => {
    switch (route.name) {
      case 'login':
        return <LoginPage auth={auth} onAuthChange={setAuth} />;
      case 'profile':
        return <ProfilePage auth={auth} />;
      case 'posts':
        return <PostsPage auth={auth} />;
      case 'recruit-matches':
        return <RecruitMatchPage auth={auth} recruitPostId={route.recruitPostId} />;
      default:
        return <HomePage auth={auth} health={health} />;
    }
  }, [auth, health, route]);

  return (
    <div className="app-shell">
      <header className="site-header">
        <button className="brand" type="button" onClick={() => navigateTo('/')}>
          DrumLink
        </button>
        <nav className="nav-links" aria-label="주요 메뉴">
          {navItems.map((item) => (
            <AppLink
              className={pathname === item.href ? 'nav-link active' : 'nav-link'}
              href={item.href}
              key={item.href}
            >
              {item.label}
            </AppLink>
          ))}
        </nav>
        <AuthBadge auth={auth} />
      </header>

      <main className="page-shell">{page}</main>
    </div>
  );
}
