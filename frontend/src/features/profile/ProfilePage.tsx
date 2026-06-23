import { useEffect, useState } from 'react';

import { UserDetails } from '../auth/UserDetails';
import type { AuthState } from '../auth/types';
import { fetchJson, formatApiError } from '../../shared/api/client';
import { ApiRequestError } from '../../shared/types/api';
import type { SaveState } from '../../shared/types/ui';
import { ProfileEditor } from './ProfileEditor';
import type { ProfileLoadState, ProfilePayload, ProfileResponse } from './types';

export function ProfilePage({ auth }: { auth: AuthState }) {
  const [profileState, setProfileState] = useState<ProfileLoadState>({ status: 'idle' });
  const [saveState, setSaveState] = useState<SaveState>({ status: 'idle' });

  useEffect(() => {
    if (auth.status !== 'authenticated') {
      setProfileState({ status: 'idle' });
      setSaveState({ status: 'idle' });
      return;
    }

    let ignore = false;

    async function loadProfile() {
      setProfileState({ status: 'loading' });
      setSaveState({ status: 'idle' });

      try {
        const response = await fetchJson<ProfileResponse>('/api/profiles/me');

        if (!ignore) {
          if (response.data) {
            setProfileState({ status: 'loaded', profile: response.data });
          } else {
            setProfileState({ status: 'missing' });
          }
        }
      } catch (error) {
        if (ignore) {
          return;
        }

        if (error instanceof ApiRequestError && error.status === 404) {
          setProfileState({ status: 'missing' });
          return;
        }

        setProfileState({
          status: 'error',
          message: error instanceof Error ? error.message : '프로필을 불러오지 못했습니다.',
        });
      }
    }

    void loadProfile();

    return () => {
      ignore = true;
    };
  }, [auth.status]);

  async function saveProfile(payload: ProfilePayload) {
    const isUpdate = profileState.status === 'loaded';
    setSaveState({ status: 'saving' });

    try {
      const response = await fetchJson<ProfileResponse>('/api/profiles/me', {
        method: isUpdate ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });

      if (response.data) {
        setProfileState({ status: 'loaded', profile: response.data });
        setSaveState({
          status: 'success',
          message: isUpdate ? '프로필을 수정했습니다.' : '프로필을 생성했습니다.',
        });
      }
    } catch (error) {
      setSaveState({
        status: 'error',
        message: formatApiError(error),
      });
    }
  }

  return (
    <section className="content-panel" aria-labelledby="profile-title">
      <p className="eyebrow">Profile</p>
      <h1 id="profile-title">내 드러머 프로필</h1>

      {auth.status !== 'authenticated' ? (
        <>
          <p className="summary">프로필을 만들려면 먼저 카카오 로그인이 필요합니다.</p>
          <a className="primary-action" href="/login">
            로그인하러 가기
          </a>
        </>
      ) : (
        <>
          <UserDetails user={auth.user} />
          <ProfileEditor
            profileState={profileState}
            saveState={saveState}
            onSubmit={saveProfile}
          />
        </>
      )}
    </section>
  );
}
