export type RecruitMatchEvidenceResponse = {
  sourceType: string;
  sourceId: string;
  text: string;
};

export type RecruitMatchResultResponse = {
  profileId: number;
  userId: number;
  nickname: string;
  finalScore: number;
  ruleScore: number;
  aiScore: number | null;
  confidence: string | null;
  summary: string | null;
  reasons: string[];
  risks: string[];
  missingInformation: string[];
  retrievedEvidence: RecruitMatchEvidenceResponse[];
  fallbackUsed: boolean;
};

export type RecruitMatchResponse = {
  requestId: string;
  results: RecruitMatchResultResponse[];
  fallbackUsed: boolean;
  warnings: string[];
};

export type RecruitMatchState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'loaded'; matches: RecruitMatchResponse }
  | { status: 'unauthorized' }
  | { status: 'error'; message: string };
