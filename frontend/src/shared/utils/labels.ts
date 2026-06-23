import { availableDays, genres, postCategories, recruitmentStatuses } from '../constants/options';
import type { AvailableDay, Genre, PostCategory, RecruitmentStatus } from '../types/domain';

export function labelForPostCategory(category: PostCategory) {
  return postCategories.find((item) => item.value === category)?.label ?? category;
}

export function labelForGenre(genre: Genre) {
  return genres.find((item) => item.value === genre)?.label ?? genre;
}

export function labelForAvailableDay(day: AvailableDay) {
  return availableDays.find((item) => item.value === day)?.label ?? day;
}

export function labelForRecruitmentStatus(status: RecruitmentStatus) {
  return recruitmentStatuses.find((item) => item.value === status)?.label ?? status;
}

export function labelForEvidenceSource(sourceType: string) {
  const labels: Record<string, string> = {
    PROFILE: '프로필',
    POST: '게시글',
    PERFORMANCE: '공연',
    RECRUIT: '모집글',
  };

  return labels[sourceType] ?? sourceType;
}
