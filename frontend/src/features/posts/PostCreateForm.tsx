import { type FormEvent, useState } from 'react';

import { availableDays, genres, postCategories, recruitmentStatuses } from '../../shared/constants/options';
import type { AvailableDay, Genre, PostCategory, RecruitmentStatus } from '../../shared/types/domain';
import { emptyToNull } from '../../shared/utils/form';
import type { PostPayload } from './types';

export function PostCreateForm({
  isSaving,
  onSubmit,
}: {
  isSaving: boolean;
  onSubmit: (payload: PostPayload) => Promise<void>;
}) {
  const [category, setCategory] = useState<PostCategory>('DRUMMER_PR');
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [region, setRegion] = useState('');
  const [performanceDate, setPerformanceDate] = useState('');
  const [venue, setVenue] = useState('');
  const [ticketPrice, setTicketPrice] = useState('');
  const [posterImageUrl, setPosterImageUrl] = useState('');
  const [bandName, setBandName] = useState('');
  const [recruitGenre, setRecruitGenre] = useState<Genre>('ROCK');
  const [recruitRegion, setRecruitRegion] = useState('');
  const [requiredCareerYears, setRequiredCareerYears] = useState('0');
  const [practiceDay, setPracticeDay] = useState<AvailableDay>('SATURDAY');
  const [contactMethod, setContactMethod] = useState('');
  const [recruitmentStatus, setRecruitmentStatus] = useState<RecruitmentStatus>('OPEN');

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    await onSubmit({
      category,
      title: title.trim(),
      content: content.trim(),
      region: emptyToNull(region),
      performance:
        category === 'PERFORMANCE'
          ? {
              performanceDate,
              venue: venue.trim(),
              ticketPrice: ticketPrice.trim() ? Number(ticketPrice) : null,
              posterImageUrl: emptyToNull(posterImageUrl),
            }
          : null,
      recruit:
        category === 'RECRUIT'
          ? {
              bandName: bandName.trim(),
              genre: recruitGenre,
              region: recruitRegion.trim(),
              requiredCareerYears: Number(requiredCareerYears),
              practiceDay,
              contactMethod: contactMethod.trim(),
              recruitmentStatus,
            }
          : null,
    });

    setTitle('');
    setContent('');
    setRegion('');
    setPerformanceDate('');
    setVenue('');
    setTicketPrice('');
    setPosterImageUrl('');
    setBandName('');
    setRecruitRegion('');
    setRequiredCareerYears('0');
    setContactMethod('');
  }

  return (
    <form className="post-form" onSubmit={handleSubmit}>
      <div className="form-heading">
        <h2>새 게시글</h2>
        <p>카테고리에 맞춰 먼저 공통 게시글로 등록합니다.</p>
      </div>

      <label className="field">
        <span>카테고리</span>
        <select value={category} onChange={(event) => setCategory(event.target.value as PostCategory)}>
          {postCategories.map((item) => (
            <option key={item.value} value={item.value}>
              {item.label}
            </option>
          ))}
        </select>
      </label>

      <label className="field">
        <span>지역</span>
        <input
          maxLength={100}
          placeholder="예: 서울"
          value={region}
          onChange={(event) => setRegion(event.target.value)}
        />
      </label>

      <label className="field wide">
        <span>제목</span>
        <input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} />
      </label>

      <label className="field wide">
        <span>내용</span>
        <textarea
          required
          maxLength={10000}
          rows={5}
          value={content}
          onChange={(event) => setContent(event.target.value)}
        />
      </label>

      {category === 'PERFORMANCE' ? (
        <>
          <label className="field">
            <span>공연 일시</span>
            <input
              required
              type="datetime-local"
              value={performanceDate}
              onChange={(event) => setPerformanceDate(event.target.value)}
            />
          </label>
          <label className="field">
            <span>공연 장소</span>
            <input
              required
              maxLength={200}
              placeholder="예: 롤링홀"
              value={venue}
              onChange={(event) => setVenue(event.target.value)}
            />
          </label>
          <label className="field">
            <span>티켓 가격</span>
            <input min={0} type="number" value={ticketPrice} onChange={(event) => setTicketPrice(event.target.value)} />
          </label>
          <label className="field">
            <span>포스터 이미지 URL</span>
            <input
              maxLength={500}
              placeholder="https://..."
              value={posterImageUrl}
              onChange={(event) => setPosterImageUrl(event.target.value)}
            />
          </label>
        </>
      ) : null}

      {category === 'RECRUIT' ? (
        <>
          <label className="field">
            <span>밴드명</span>
            <input required maxLength={100} value={bandName} onChange={(event) => setBandName(event.target.value)} />
          </label>
          <label className="field">
            <span>모집 장르</span>
            <select value={recruitGenre} onChange={(event) => setRecruitGenre(event.target.value as Genre)}>
              {genres.map((genre) => (
                <option key={genre.value} value={genre.value}>
                  {genre.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>모집 지역</span>
            <input
              required
              maxLength={100}
              placeholder="예: 서울"
              value={recruitRegion}
              onChange={(event) => setRecruitRegion(event.target.value)}
            />
          </label>
          <label className="field">
            <span>필요 경력</span>
            <input
              min={0}
              max={80}
              required
              type="number"
              value={requiredCareerYears}
              onChange={(event) => setRequiredCareerYears(event.target.value)}
            />
          </label>
          <label className="field">
            <span>합주 요일</span>
            <select value={practiceDay} onChange={(event) => setPracticeDay(event.target.value as AvailableDay)}>
              {availableDays.map((day) => (
                <option key={day.value} value={day.value}>
                  {day.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>모집 상태</span>
            <select
              value={recruitmentStatus}
              onChange={(event) => setRecruitmentStatus(event.target.value as RecruitmentStatus)}
            >
              {recruitmentStatuses.map((status) => (
                <option key={status.value} value={status.value}>
                  {status.label}
                </option>
              ))}
            </select>
          </label>
          <label className="field wide">
            <span>연락 방법</span>
            <input
              required
              maxLength={255}
              placeholder="예: 카카오 오픈채팅 링크, 인스타 DM"
              value={contactMethod}
              onChange={(event) => setContactMethod(event.target.value)}
            />
          </label>
        </>
      ) : null}

      <div className="form-actions">
        <button className="primary-action" disabled={isSaving} type="submit">
          {isSaving ? '등록 중...' : '게시글 등록'}
        </button>
      </div>
    </form>
  );
}
