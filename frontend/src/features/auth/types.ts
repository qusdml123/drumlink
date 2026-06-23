export type AuthUser = {
  id: number;
  email: string | null;
  provider: 'KAKAO';
  providerId: string;
  nickname: string;
  role: 'USER' | 'ADMIN';
};

export type AuthState =
  | { status: 'loading' }
  | { status: 'authenticated'; user: AuthUser }
  | { status: 'anonymous' }
  | { status: 'error'; message: string };
