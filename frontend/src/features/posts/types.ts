import type { AvailableDay, Genre, PostCategory, RecruitmentStatus } from '../../shared/types/domain';

export type PerformancePostPayload = {
  performanceDate: string;
  venue: string;
  ticketPrice: number | null;
  posterImageUrl: string | null;
};

export type RecruitPostPayload = {
  bandName: string;
  genre: Genre;
  region: string;
  requiredCareerYears: number;
  practiceDay: AvailableDay;
  contactMethod: string;
  recruitmentStatus: RecruitmentStatus;
};

export type PostPayload = {
  category: PostCategory;
  title: string;
  content: string;
  region: string | null;
  performance: PerformancePostPayload | null;
  recruit: RecruitPostPayload | null;
};

export type PostResponse = {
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

export type CommentResponse = {
  id: number;
  postId: number;
  userId: number;
  content: string;
  createdAt: string;
};

export type PostListState =
  | { status: 'loading' }
  | { status: 'loaded'; posts: PostResponse[] }
  | { status: 'error'; message: string };

export type CommentListState =
  | { status: 'loading' }
  | { status: 'loaded'; comments: CommentResponse[] }
  | { status: 'error'; message: string };
