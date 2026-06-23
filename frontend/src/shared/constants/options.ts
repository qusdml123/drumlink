import type { AvailableDay, Genre, PostCategory, RecruitmentStatus } from '../types/domain';

export const navItems = [
  { href: '/', label: '홈' },
  { href: '/login', label: '로그인' },
  { href: '/profile', label: '내 프로필' },
  { href: '/posts', label: '게시글' },
];

export const genres: { value: Genre; label: string }[] = [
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

export const availableDays: { value: AvailableDay; label: string }[] = [
  { value: 'MONDAY', label: '월' },
  { value: 'TUESDAY', label: '화' },
  { value: 'WEDNESDAY', label: '수' },
  { value: 'THURSDAY', label: '목' },
  { value: 'FRIDAY', label: '금' },
  { value: 'SATURDAY', label: '토' },
  { value: 'SUNDAY', label: '일' },
];

export const postCategories: { value: PostCategory; label: string }[] = [
  { value: 'PERFORMANCE', label: '공연 홍보' },
  { value: 'DRUMMER_PR', label: '드러머 PR' },
  { value: 'RECRUIT', label: '멤버 모집' },
];

export const recruitmentStatuses: { value: RecruitmentStatus; label: string }[] = [
  { value: 'OPEN', label: '모집 중' },
  { value: 'CLOSED', label: '마감' },
];
