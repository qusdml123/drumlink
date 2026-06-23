import { fetchJson } from '../../shared/api/client';
import type { RecruitMatchResponse } from './types';

export async function fetchRecruitMatches(recruitPostId: number) {
  return fetchJson<RecruitMatchResponse>(`/api/recruits/${recruitPostId}/matches`);
}
