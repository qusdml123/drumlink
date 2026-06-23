import { fetchJson } from '../../shared/api/client';
import type { ProfilePayload, ProfileResponse } from './types';

export async function fetchMyProfile() {
  return fetchJson<ProfileResponse>('/api/profiles/me');
}

export async function saveMyProfile(payload: ProfilePayload, isUpdate: boolean) {
  return fetchJson<ProfileResponse>('/api/profiles/me', {
    method: isUpdate ? 'PUT' : 'POST',
    body: JSON.stringify(payload),
  });
}
