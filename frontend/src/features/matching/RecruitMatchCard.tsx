import { labelForEvidenceSource } from '../../shared/utils/labels';
import type { RecruitMatchResultResponse } from './types';

export function RecruitMatchCard({ match }: { match: RecruitMatchResultResponse }) {
  const reasons = match.reasons ?? [];
  const risks = match.risks ?? [];
  const missingInformation = match.missingInformation ?? [];
  const evidence = match.retrievedEvidence ?? [];

  return (
    <article className="match-card">
      <div className="match-card-header">
        <div>
          <span className="match-rank-label">Profile #{match.profileId}</span>
          <h2>{match.nickname}</h2>
          <p>{match.summary ?? '추천 요약이 아직 없습니다.'}</p>
        </div>
        <div className="score-badge" aria-label={`최종 점수 ${match.finalScore}점`}>
          <strong>{match.finalScore}</strong>
          <span>점</span>
        </div>
      </div>

      <dl className="match-score-grid">
        <div>
          <dt>Rule</dt>
          <dd>{match.ruleScore}</dd>
        </div>
        <div>
          <dt>AI</dt>
          <dd>{match.aiScore ?? '-'}</dd>
        </div>
        <div>
          <dt>Confidence</dt>
          <dd>{match.confidence ?? '-'}</dd>
        </div>
        <div>
          <dt>Mode</dt>
          <dd>{match.fallbackUsed ? 'Fallback' : 'AI'}</dd>
        </div>
      </dl>

      <div className="match-detail-grid">
        <MatchTextList title="추천 이유" items={reasons} emptyText="표시할 추천 이유가 없습니다." />
        <MatchTextList title="위험 요소" items={risks} emptyText="표시할 위험 요소가 없습니다." />
        <MatchTextList
          title="부족한 정보"
          items={missingInformation}
          emptyText="추가로 필요한 정보가 없습니다."
        />
      </div>

      <section className="evidence-section" aria-label={`${match.nickname} 근거`}>
        <h3>근거</h3>
        {evidence.length === 0 ? (
          <p className="match-muted">연결된 RAG evidence가 없습니다.</p>
        ) : (
          <ul className="evidence-list">
            {evidence.map((item, index) => (
              <li key={`${item.sourceType}-${item.sourceId}-${index}`}>
                <span>
                  {labelForEvidenceSource(item.sourceType)} #{item.sourceId}
                </span>
                <p>{item.text}</p>
              </li>
            ))}
          </ul>
        )}
      </section>
    </article>
  );
}

function MatchTextList({
  title,
  items,
  emptyText,
}: {
  title: string;
  items: string[];
  emptyText: string;
}) {
  return (
    <section className="match-text-block">
      <h3>{title}</h3>
      {items.length === 0 ? (
        <p>{emptyText}</p>
      ) : (
        <ul>
          {items.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      )}
    </section>
  );
}
