import type { SaveState } from '../../shared/types/ui';
import { ProfileForm } from './ProfileForm';
import type { ProfileLoadState, ProfilePayload } from './types';

export function ProfileEditor({
  profileState,
  saveState,
  onSubmit,
}: {
  profileState: ProfileLoadState;
  saveState: SaveState;
  onSubmit: (payload: ProfilePayload) => Promise<void>;
}) {
  if (profileState.status === 'loading' || profileState.status === 'idle') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        프로필을 불러오는 중
      </div>
    );
  }

  if (profileState.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>프로필 조회 실패</strong>
        <span>{profileState.message}</span>
      </div>
    );
  }

  const profile = profileState.status === 'loaded' ? profileState.profile : null;

  return (
    <div className="profile-section">
      <div>
        <h2>{profile ? '프로필 수정' : '프로필 생성'}</h2>
        <p>
          {profile
            ? '현재 공개 프로필 정보를 수정합니다.'
            : '아직 드러머 프로필이 없습니다. 첫 프로필을 만들면 공개 검색과 매칭에 사용할 수 있습니다.'}
        </p>
      </div>

      <ProfileForm
        key={profile?.id ?? 'new-profile'}
        initialProfile={profile}
        isSaving={saveState.status === 'saving'}
        onSubmit={onSubmit}
      />

      {saveState.status === 'success' ? (
        <div className="result result-success">
          <strong>저장 완료</strong>
          <span>{saveState.message}</span>
        </div>
      ) : null}

      {saveState.status === 'error' ? (
        <div className="result result-error" role="alert">
          <strong>저장 실패</strong>
          <span>{saveState.message}</span>
        </div>
      ) : null}
    </div>
  );
}
