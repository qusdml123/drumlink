export type AppRoute =
  | { name: 'home'; path: string }
  | { name: 'login'; path: string }
  | { name: 'profile'; path: string }
  | { name: 'posts'; path: string }
  | { name: 'recruit-matches'; path: string; recruitPostId: number };

export function parseRoute(pathname: string): AppRoute {
  if (pathname === '/login') {
    return { name: 'login', path: pathname };
  }

  if (pathname === '/profile') {
    return { name: 'profile', path: pathname };
  }

  if (pathname === '/posts') {
    return { name: 'posts', path: pathname };
  }

  const recruitMatch = pathname.match(/^\/recruits\/(\d+)\/matches$/);

  if (recruitMatch) {
    return {
      name: 'recruit-matches',
      path: pathname,
      recruitPostId: Number(recruitMatch[1]),
    };
  }

  return { name: 'home', path: '/' };
}

export function navigateTo(href: string) {
  window.history.pushState(null, '', href);
  window.dispatchEvent(new PopStateEvent('popstate'));
}

export function isInternalAppHref(href: string) {
  return href.startsWith('/') && !href.startsWith('/api/') && !href.startsWith('/oauth2/');
}
