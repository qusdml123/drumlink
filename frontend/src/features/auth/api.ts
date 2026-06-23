import { fetchJson, refreshAuth } from '../../shared/api/client';
import type { ApiResponse } from '../../shared/types/api';
import type { AuthState, AuthUser } from './types';

export async function fetchCurrentUser(): Promise<AuthState> {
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

export async function logout() {
  return fetchJson<null>('/api/auth/logout', { method: 'POST' });
}
