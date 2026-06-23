import type { AvailableDay, Genre } from '../../shared/types/domain';

export type ProfilePayload = {
  region: string;
  careerYears: number;
  genres: Genre[];
  introduction: string | null;
  youtubeUrl: string | null;
  instagramUrl: string | null;
  availableDays: AvailableDay[];
  isPublic: boolean;
};

export type ProfileResponse = ProfilePayload & {
  id: number;
  userId: number;
  createdAt: string;
  updatedAt: string;
};

export type ProfileLoadState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'missing' }
  | { status: 'loaded'; profile: ProfileResponse }
  | { status: 'error'; message: string };
