import { type FormEvent, useState } from 'react';

import { availableDays, genres } from '../../shared/constants/options';
import type { AvailableDay, Genre } from '../../shared/types/domain';
import { emptyToNull, toggleValue } from '../../shared/utils/form';
import type { ProfilePayload, ProfileResponse } from './types';

export function ProfileForm({
  initialProfile,
  isSaving,
  onSubmit,
}: {
  initialProfile: ProfileResponse | null;
  isSaving: boolean;
  onSubmit: (payload: ProfilePayload) => Promise<void>;
}) {
  const [region, setRegion] = useState(initialProfile?.region ?? '');
  const [careerYears, setCareerYears] = useState(String(initialProfile?.careerYears ?? 0));
  const [selectedGenres, setSelectedGenres] = useState<Genre[]>(initialProfile?.genres ?? ['ROCK']);
  const [introduction, setIntroduction] = useState(initialProfile?.introduction ?? '');
  const [youtubeUrl, setYoutubeUrl] = useState(initialProfile?.youtubeUrl ?? '');
  const [instagramUrl, setInstagramUrl] = useState(initialProfile?.instagramUrl ?? '');
  const [selectedDays, setSelectedDays] = useState<AvailableDay[]>(
    initialProfile?.availableDays ?? ['SATURDAY'],
  );
  const [isPublic, setIsPublic] = useState(initialProfile?.isPublic ?? true);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    await onSubmit({
      region: region.trim(),
      careerYears: Number(careerYears),
      genres: selectedGenres,
      introduction: emptyToNull(introduction),
      youtubeUrl: emptyToNull(youtubeUrl),
      instagramUrl: emptyToNull(instagramUrl),
      availableDays: selectedDays,
      isPublic,
    });
  }

  return (
    <form className="profile-form" onSubmit={handleSubmit}>
      <label className="field">
        <span>활동 지역</span>
        <input
          required
          maxLength={100}
          placeholder="예: 서울, 경기, 부산"
          value={region}
          onChange={(event) => setRegion(event.target.value)}
        />
      </label>

      <label className="field">
        <span>경력 연차</span>
        <input
          required
          min={0}
          max={80}
          type="number"
          value={careerYears}
          onChange={(event) => setCareerYears(event.target.value)}
        />
      </label>

      <fieldset className="field">
        <legend>장르</legend>
        <div className="choice-grid">
          {genres.map((genre) => (
            <label className="choice" key={genre.value}>
              <input
                checked={selectedGenres.includes(genre.value)}
                type="checkbox"
                onChange={() => setSelectedGenres(toggleValue(selectedGenres, genre.value))}
              />
              <span>{genre.label}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <label className="field wide">
        <span>소개</span>
        <textarea
          maxLength={2000}
          rows={5}
          placeholder="연주 스타일, 선호하는 팀 분위기, 공연/합주 경험 등을 적어주세요."
          value={introduction}
          onChange={(event) => setIntroduction(event.target.value)}
        />
      </label>

      <label className="field">
        <span>YouTube URL</span>
        <input
          maxLength={500}
          placeholder="https://youtube.com/..."
          value={youtubeUrl}
          onChange={(event) => setYoutubeUrl(event.target.value)}
        />
      </label>

      <label className="field">
        <span>Instagram URL</span>
        <input
          maxLength={500}
          placeholder="https://instagram.com/..."
          value={instagramUrl}
          onChange={(event) => setInstagramUrl(event.target.value)}
        />
      </label>

      <fieldset className="field wide">
        <legend>가능 요일</legend>
        <div className="choice-grid compact">
          {availableDays.map((day) => (
            <label className="choice" key={day.value}>
              <input
                checked={selectedDays.includes(day.value)}
                type="checkbox"
                onChange={() => setSelectedDays(toggleValue(selectedDays, day.value))}
              />
              <span>{day.label}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <label className="switch-field wide">
        <input
          checked={isPublic}
          type="checkbox"
          onChange={(event) => setIsPublic(event.target.checked)}
        />
        <span>
          <strong>공개 프로필</strong>
          <small>켜두면 다른 사용자가 검색과 매칭 결과에서 볼 수 있습니다.</small>
        </span>
      </label>

      <div className="form-actions">
        <button
          className="primary-action"
          disabled={isSaving || selectedGenres.length === 0 || selectedDays.length === 0}
          type="submit"
        >
          {isSaving ? '저장 중...' : initialProfile ? '프로필 수정' : '프로필 생성'}
        </button>
      </div>
    </form>
  );
}
