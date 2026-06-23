import { ApiRequestError, type ApiResponse } from '../types/api';

export async function fetchJson<T>(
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

export async function refreshAuth() {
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

export function formatApiError(error: unknown) {
  if (error instanceof ApiRequestError) {
    const fieldMessage = error.errorBody?.fieldErrors
      ?.map((fieldError) => `${fieldError.field}: ${fieldError.message}`)
      .join(', ');

    return fieldMessage ?? error.message;
  }

  return error instanceof Error ? error.message : '요청을 처리하지 못했습니다.';
}
